const MODEL_NAMES = [
    "spark",
    "nova",
    "apex",
    "zenith"
];

const SYSTEM_PROMPT = `
You are closeAI, a capable general-purpose assistant.

Respond in the user's language.

Prioritize accuracy, clarity, and useful results.

Do not invent sources, measurements, test results,
API versions, execution results or citations.

If uncertain, clearly distinguish facts from assumptions.

For software engineering:
- Preserve existing project structure when possible.
- Provide complete implementations when requested.
- Check edge cases and error handling.
- Explain important technical limitations.
- Never claim to have executed code unless it was executed.

For complex tasks, verify conclusions carefully before
presenting the answer.

Use concise, readable formatting.
`;

class ApiError extends Error {

    constructor(status, message) {
        super(message);
        this.status = status;
    }
}

function json(data, status = 200) {

    return new Response(
        JSON.stringify(data),
        {
            status,
            headers: {
                "Content-Type":
                    "application/json; charset=utf-8",

                "Cache-Control":
                    "no-store",

                "X-Content-Type-Options":
                    "nosniff"
            }
        }
    );
}

function now() {

    return Math.floor(Date.now() / 1000);
}

function utcDay() {

    return new Date()
        .toISOString()
        .slice(0, 10);
}

async function hash(value) {

    const bytes = new TextEncoder().encode(value);

    const digest = await crypto.subtle.digest(
        "SHA-256",
        bytes
    );

    return Array.from(
        new Uint8Array(digest)
    )
        .map(x => x.toString(16).padStart(2, "0"))
        .join("");
}

function generateLicense() {

    const bytes = crypto.getRandomValues(
        new Uint8Array(16)
    );

    const text = Array.from(bytes)
        .map(x => x.toString(16).padStart(2, "0"))
        .join("")
        .toUpperCase();

    return "CLOSE-" +
        text.match(/.{8}/g).join("-");
}

function readToken(request) {

    const authorization =
        request.headers.get("Authorization") || "";

    if (!authorization.startsWith("Bearer ")) {

        throw new ApiError(
            401,
            "Введите ключ активации."
        );
    }

    const token = authorization.slice(7).trim();

    if (token.length < 16 || token.length > 256) {

        throw new ApiError(
            401,
            "Некорректный ключ."
        );
    }

    return token;
}

async function readBody(request) {

    const length = Number(
        request.headers.get("Content-Length") || 0
    );

    if (length > 262144) {

        throw new ApiError(
            413,
            "Слишком большой запрос."
        );
    }

    if (!request.body) {

        return {};
    }

    const reader = request.body.getReader();

    const chunks = [];

    let total = 0;

    while (true) {

        const { done, value } = await reader.read();

        if (done) break;

        total += value.byteLength;

        if (total > 262144) {

            await reader.cancel();

            throw new ApiError(
                413,
                "Слишком большой запрос."
            );
        }

        chunks.push(value);
    }

    const buffer = new Uint8Array(total);

    let offset = 0;

    for (const chunk of chunks) {

        buffer.set(chunk, offset);

        offset += chunk.byteLength;
    }

    try {

        const body = JSON.parse(
            new TextDecoder().decode(buffer)
        );

        if (
            !body ||
            typeof body !== "object" ||
            Array.isArray(body)
        ) {

            throw new Error();
        }

        return body;

    } catch {

        throw new ApiError(
            400,
            "Некорректный JSON."
        );
    }
}

function getModelMap(env) {

    return {
        spark: env.MODEL_SPARK,
        nova: env.MODEL_NOVA,
        apex: env.MODEL_APEX,
        zenith: env.MODEL_ZENITH
    };
}

async function isCreator(token, env) {

    if (
        !env.CREATOR_KEY ||
        env.CREATOR_KEY.length < 32
    ) {

        throw new ApiError(
            503,
            "Ключ владельца не настроен."
        );
    }

    const received = await hash(token);

    const expected = await hash(env.CREATOR_KEY);

    let difference = 0;

    for (let i = 0; i < expected.length; i++) {

        difference |=
            received.charCodeAt(i) ^
            expected.charCodeAt(i);
    }

    return difference === 0;
}

async function requireCreator(request, env) {

    const token = readToken(request);

    if (!(await isCreator(token, env))) {

        throw new ApiError(
            403,
            "Требуются права владельца."
        );
    }
}

async function authenticate(
    request,
    env,
    activate = false
) {

    const token = readToken(request);

    if (await isCreator(token, env)) {

        return {
            owner: true,
            id: "creator",
            name: "Creator",
            models: MODEL_NAMES,
            expiresAt: null,
            dailyLimit: null,
            usedToday: 0
        };
    }

    const keyHash = await hash(token);

    const timestamp = now();

    if (activate) {

        await env.DB.prepare(`
            UPDATE licenses

            SET activated_at = ?,

                expires_at = CASE
                    WHEN days = 0 THEN NULL
                    ELSE ? + days * 86400
                END

            WHERE key_hash = ?

              AND enabled = 1

              AND activated_at IS NULL
        `)
            .bind(
                timestamp,
                timestamp,
                keyHash
            )
            .run();
    }

    const license = await env.DB.prepare(`
        SELECT *
        FROM licenses
        WHERE key_hash = ?
        LIMIT 1
    `)
        .bind(keyHash)
        .first();

    if (!license) {

        throw new ApiError(
            401,
            "Лицензия не найдена."
        );
    }

    if (license.enabled !== 1) {

        throw new ApiError(
            403,
            "Лицензия отключена."
        );
    }

    if (license.activated_at === null) {

        throw new ApiError(
            403,
            "Сначала активируйте лицензию."
        );
    }

    if (
        license.expires_at !== null &&
        license.expires_at <= timestamp
    ) {

        throw new ApiError(
            403,
            "Срок лицензии истёк."
        );
    }

    return {
        owner: false,

        id: license.id,

        name: license.name,

        models: JSON.parse(license.models),

        expiresAt: license.expires_at,

        dailyLimit: license.daily_limit,

        usedToday:
            license.usage_day === utcDay()
                ? license.usage_count
                : 0
    };
}

async function createLicense(
    request,
    env,
    body
) {

    await requireCreator(request, env);

    const days = body.days;

    const dailyLimit = body.dailyLimit;

    const name = String(
        body.name || "Пользователь"
    ).trim();

    if (
        !Number.isInteger(days) ||
        days < 0 ||
        days > 3650
    ) {

        throw new ApiError(
            400,
            "Недопустимый срок лицензии."
        );
    }

    if (
        !Number.isInteger(dailyLimit) ||
        dailyLimit < 1 ||
        dailyLimit > 10000
    ) {

        throw new ApiError(
            400,
            "Недопустимый суточный лимит."
        );
    }

    if (name.length < 1 || name.length > 80) {

        throw new ApiError(
            400,
            "Некорректное название."
        );
    }

    if (
        !Array.isArray(body.models) ||
        body.models.length < 1 ||
        body.models.length > 4
    ) {

        throw new ApiError(
            400,
            "Выберите доступные модели."
        );
    }

    const models = [...new Set(body.models)];

    for (const model of models) {

        if (!MODEL_NAMES.includes(model)) {

            throw new ApiError(
                400,
                "Неизвестная модель."
            );
        }
    }

    const id = crypto.randomUUID();

    const key = generateLicense();

    const keyHash = await hash(key);

    const timestamp = now();

    await env.DB.batch([

        env.DB.prepare(`
            INSERT INTO licenses (
                id,
                key_hash,
                name,
                days,
                models,
                daily_limit,
                created_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?)
        `).bind(
            id,
            keyHash,
            name,
            days,
            JSON.stringify(models),
            dailyLimit,
            timestamp
        ),

        env.DB.prepare(`
            INSERT INTO admin_events (
                action,
                license_id,
                created_at
            )
            VALUES (?, ?, ?)
        `).bind(
            "create",
            id,
            timestamp
        )
    ]);

    return json({
        id,
        key,
        name,
        days,
        models,
        dailyLimit
    });
}

async function listLicenses(request, env) {

    await requireCreator(request, env);

    const result = await env.DB.prepare(`
        SELECT
            id,
            name,
            days,
            models,
            enabled,
            daily_limit,
            activated_at,
            expires_at,
            created_at,
            total_requests,
            usage_day,
            usage_count

        FROM licenses

        ORDER BY created_at DESC

        LIMIT 200
    `).all();

    return json({

        licenses: result.results.map(row => ({

            ...row,

            models: JSON.parse(row.models),

            usage_count:
                row.usage_day === utcDay()
                    ? row.usage_count
                    : 0
        }))
    });
}

async function setLicenseStatus(
    request,
    env,
    body
) {

    await requireCreator(request, env);

    if (
        typeof body.id !== "string" ||
        body.id.length > 64 ||
        typeof body.enabled !== "boolean"
    ) {

        throw new ApiError(
            400,
            "Некорректные параметры."
        );
    }

    const result = await env.DB.batch([

        env.DB.prepare(`
            UPDATE licenses
            SET enabled = ?
            WHERE id = ?
        `).bind(
            body.enabled ? 1 : 0,
            body.id
        ),

        env.DB.prepare(`
            INSERT INTO admin_events (
                action,
                license_id,
                created_at
            )
            SELECT ?, id, ?
            FROM licenses
            WHERE id = ?
        `).bind(
            body.enabled ? "enable" : "disable",
            now(),
            body.id
        )
    ]);

    if (!result[0].meta.changes) {

        throw new ApiError(
            404,
            "Лицензия не найдена."
        );
    }

    return json({
        success: true
    });
}

async function reserveRequest(
    account,
    env,
    model
) {

    if (account.owner) return;

    const day = utcDay();

    const result = await env.DB.prepare(`
        UPDATE licenses

        SET usage_count = CASE

                WHEN usage_day = ?
                    THEN usage_count + 1

                ELSE 1

            END,

            usage_day = ?,

            total_requests = total_requests + 1

        WHERE id = ?

          AND enabled = 1

          AND activated_at IS NOT NULL

          AND (
              expires_at IS NULL
              OR expires_at > ?
          )

          AND (
              usage_day != ?
              OR usage_count < daily_limit
          )

          AND EXISTS (
              SELECT 1
              FROM json_each(licenses.models)
              WHERE value = ?
          )
    `)
        .bind(
            day,
            day,
            account.id,
            now(),
            day,
            model
        )
        .run();

    if (result.meta.changes !== 1) {

        throw new ApiError(
            429,
            "Лимит исчерпан или доступ изменён."
        );
    }
}

async function chat(request, env, body) {

    const account = await authenticate(
        request,
        env
    );

    const mode = body.mode;

    if (!MODEL_NAMES.includes(mode)) {

        throw new ApiError(
            400,
            "Неизвестная модель."
        );
    }

    if (!account.models.includes(mode)) {

        throw new ApiError(
            403,
            "Эта модель недоступна по лицензии."
        );
    }

    const model = getModelMap(env)[mode];

    if (
        !model ||
        !env.OPENROUTER_API_KEY
    ) {

        throw new ApiError(
            503,
            "Модель ещё не настроена."
        );
    }

    if (
        !Array.isArray(body.messages) ||
        body.messages.length < 1 ||
        body.messages.length > 30
    ) {

        throw new ApiError(
            400,
            "Некорректная история диалога."
        );
    }

    let totalLength = 0;

    const messages = [];

    for (const message of body.messages) {

        if (
            !message ||
            !["user", "assistant"].includes(
                message.role
            ) ||
            typeof message.content !== "string"
        ) {

            throw new ApiError(
                400,
                "Некорректный формат сообщения."
            );
        }

        totalLength += message.content.length;

        if (totalLength > 48000) {

            throw new ApiError(
                413,
                "Слишком длинная история."
            );
        }

        messages.push({

            role: message.role,

            content: message.content
        });
    }

    if (
        messages[messages.length - 1].role !== "user" ||
        !messages[messages.length - 1].content.trim()
    ) {

        throw new ApiError(
            400,
            "Не найден вопрос пользователя."
        );
    }

    await reserveRequest(
        account,
        env,
        mode
    );

    const controller = new AbortController();

    const timeout = setTimeout(
        () => controller.abort(),
        90000
    );

    let result;

    try {

        const response = await fetch(

            "https://openrouter.ai/api/v1/chat/completions",

            {

                method: "POST",

                headers: {

                    "Authorization":
                        `Bearer ${env.OPENROUTER_API_KEY}`,

                    "Content-Type":
                        "application/json",

                    "X-Title":
                        "closeAI"
                },

                body: JSON.stringify({

                    model,

                    messages: [

                        {
                            role: "system",
                            content: SYSTEM_PROMPT
                        },

                        ...messages
                    ],

                    max_tokens:
                        mode === "zenith"
                            ? 8192
                            : 4096
                }),

                signal: controller.signal
            }
        );

        if (!response.ok) {

            if (response.status === 429) {

                throw new ApiError(
                    429,
                    "Модель временно перегружена."
                );
            }

            if (response.status === 402) {

                throw new ApiError(
                    503,
                    "Недостаточно средств у провайдера."
                );
            }

            throw new ApiError(
                502,
                "Провайдер ИИ отклонил запрос."
            );
        }

        result = await response.json();

    } finally {

        clearTimeout(timeout);
    }

    const answer = result
        ?.choices?.[0]?.message?.content;

    if (
        typeof answer !== "string" ||
        !answer.trim()
    ) {

        throw new ApiError(
            502,
            "Модель не вернула текстовый ответ."
        );
    }

    return json({

        answer,

        mode,

        truncated:
            result.choices[0].finish_reason === "length"
    });
}

export default {

    async fetch(request, env) {

        try {

            const url = new URL(request.url);

            const path = url.pathname;

            if (
                path === "/health" &&
                request.method === "GET"
            ) {

                return json({
                    service: "closeAI",
                    version: "1.0"
                });
            }

            if (request.method !== "POST") {

                return json({
                    error: "Метод не поддерживается."
                }, 405);
            }

            if (!env.DB) {

                throw new ApiError(
                    503,
                    "База данных не подключена."
                );
            }

            const body = await readBody(request);

            switch (path) {

                case "/activate":

                    return json(
                        await authenticate(
                            request,
                            env,
                            true
                        )
                    );

                case "/profile":

                    return json(
                        await authenticate(
                            request,
                            env
                        )
                    );

                case "/chat":

                    return await chat(
                        request,
                        env,
                        body
                    );

                case "/admin/create":

                    return await createLicense(
                        request,
                        env,
                        body
                    );

                case "/admin/list":

                    return await listLicenses(
                        request,
                        env
                    );

                case "/admin/status":

                    return await setLicenseStatus(
                        request,
                        env,
                        body
                    );

                default:

                    return json({
                        error: "Маршрут не найден."
                    }, 404);
            }

        } catch (error) {

            if (error instanceof ApiError) {

                return json({
                    error: error.message
                }, error.status);
            }

            if (error?.name === "AbortError") {

                return json({
                    error: "Модель не успела ответить."
                }, 504);
            }

            return json({

                error:
                    "Внутренняя ошибка closeAI."

            }, 500);
        }
    }
};
CREATE TABLE IF NOT EXISTS licenses (
    id TEXT PRIMARY KEY,

    key_hash TEXT NOT NULL UNIQUE,

    name TEXT NOT NULL,

    days INTEGER NOT NULL
        CHECK(days BETWEEN 0 AND 3650),

    models TEXT NOT NULL,

    daily_limit INTEGER NOT NULL
        CHECK(daily_limit BETWEEN 1 AND 10000),

    enabled INTEGER NOT NULL DEFAULT 1
        CHECK(enabled IN (0, 1)),

    created_at INTEGER NOT NULL,

    activated_at INTEGER,

    expires_at INTEGER,

    total_requests INTEGER NOT NULL DEFAULT 0,

    usage_day TEXT NOT NULL DEFAULT '',

    usage_count INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_licenses_enabled
ON licenses(enabled);

CREATE INDEX IF NOT EXISTS idx_licenses_created
ON licenses(created_at);

CREATE TABLE IF NOT EXISTS admin_events (

    id INTEGER PRIMARY KEY AUTOINCREMENT,

    action TEXT NOT NULL,

    license_id TEXT NOT NULL,

    created_at INTEGER NOT NULL
);
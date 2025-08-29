CREATE TABLE IF NOT EXISTS buckets (
  name TEXT PRIMARY KEY,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS namespace_entries (
  path TEXT PRIMARY KEY,
  bucket TEXT NOT NULL REFERENCES buckets(name) ON DELETE CASCADE,
  name TEXT NOT NULL,
  parent_path TEXT,
  type TEXT NOT NULL CHECK (type IN ('FILE','DIRECTORY')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_namespace_parent ON namespace_entries(bucket, parent_path);

CREATE TABLE IF NOT EXISTS file_metadata (
  path TEXT PRIMARY KEY REFERENCES namespace_entries(path) ON DELETE CASCADE,
  size_bytes BIGINT NOT NULL,
  block_count INT NOT NULL,
  block_size INT NOT NULL,
  block_hashes JSONB NOT NULL
);

CREATE TABLE IF NOT EXISTS block_locations (
  block_hash TEXT PRIMARY KEY,
  replica_nodes JSONB NOT NULL,
  ref_count BIGINT NOT NULL DEFAULT 0,
  last_used_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

DO $$ BEGIN
  CREATE TYPE wal_status AS ENUM ('PENDING','APPLIED','ROLLED_BACK');
EXCEPTION WHEN duplicate_object THEN null; END $$;

CREATE TABLE IF NOT EXISTS wal_entries (
  id BIGSERIAL PRIMARY KEY,
  op_type TEXT NOT NULL,
  path TEXT NOT NULL,
  payload JSONB NOT NULL,
  status wal_status NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

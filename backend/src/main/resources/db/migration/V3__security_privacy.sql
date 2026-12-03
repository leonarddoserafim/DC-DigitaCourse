alter table users add column email_verified boolean not null default false;
alter table users add column pending_email varchar(180);
alter table users add column session_version integer not null default 0;

create table auth_sessions (
    id uuid primary key,
    user_id uuid not null references users(id) on delete cascade,
    created_at timestamptz not null default now(),
    last_used_at timestamptz not null default now(),
    expires_at timestamptz not null,
    revoked_at timestamptz,
    user_agent varchar(255),
    ip varchar(64)
);

create index auth_sessions_user_idx on auth_sessions(user_id, created_at desc);

create table refresh_tokens (
    id uuid primary key,
    session_id uuid not null references auth_sessions(id) on delete cascade,
    token_hash varchar(64) not null unique,
    created_at timestamptz not null default now(),
    expires_at timestamptz not null,
    revoked_at timestamptz,
    replaced_by uuid
);

create index refresh_tokens_session_idx on refresh_tokens(session_id);

create table auth_tokens (
    id uuid primary key,
    user_id uuid not null references users(id) on delete cascade,
    type varchar(40) not null,
    token_hash varchar(64) not null unique,
    target_email varchar(180),
    created_at timestamptz not null default now(),
    expires_at timestamptz not null,
    used_at timestamptz
);

create index auth_tokens_user_type_idx on auth_tokens(user_id, type);

create table user_consents (
    id uuid primary key,
    user_id uuid not null references users(id) on delete cascade,
    kind varchar(40) not null,
    version varchar(20) not null,
    accepted_at timestamptz not null default now(),
    ip varchar(64)
);

create index user_consents_user_idx on user_consents(user_id, accepted_at desc);

create table audit_log (
    id uuid primary key,
    user_id uuid,
    action varchar(60) not null,
    detail varchar(500),
    ip varchar(64),
    user_agent varchar(255),
    created_at timestamptz not null default now()
);

create index audit_log_user_created_idx on audit_log(user_id, created_at desc);

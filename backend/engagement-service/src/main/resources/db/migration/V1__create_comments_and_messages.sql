create table comments (
    id         uuid primary key,
    post_slug  varchar(120)  not null,
    post_title varchar(160)  not null,
    author     varchar(80)   not null,
    body       varchar(3000) not null,
    status     varchar(10)   not null check (status in ('PENDING', 'APPROVED', 'REJECTED')),
    created_at timestamptz   not null
);
create index comments_by_post on comments (post_slug, created_at) where status = 'APPROVED';
create index comments_by_status on comments (status, created_at);

create table messages (
    id         uuid primary key,
    name       varchar(80)   not null,
    email      varchar(254)  not null,
    body       varchar(5000) not null,
    is_read    boolean       not null default false,
    created_at timestamptz   not null
);
create index messages_by_date on messages (created_at desc);

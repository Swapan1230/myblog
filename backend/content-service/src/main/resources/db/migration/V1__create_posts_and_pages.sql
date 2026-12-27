create table posts (
    id           uuid primary key,
    slug         varchar(120)  not null unique,
    title        varchar(160)  not null,
    summary      varchar(300)  not null,
    body         text          not null,
    published_at timestamptz,
    created_at   timestamptz   not null,
    updated_at   timestamptz   not null
);
create index posts_by_date on posts (published_at desc) where published_at is not null;

create table post_tags (
    post_id uuid        not null references posts on delete cascade,
    tag     varchar(40) not null,
    primary key (post_id, tag)
);
create index post_tags_by_tag on post_tags (tag);

create table pages (
    name       varchar(40) primary key,
    body       text        not null,
    updated_at timestamptz not null default now()
);

insert into pages (name, body) values
    ('home', 'This is where I write things down.'),
    ('about', 'I''m Swapan Bhowmik, and this is my personal site.');

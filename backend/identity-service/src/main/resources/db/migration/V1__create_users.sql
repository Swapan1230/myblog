create table users (
    username      varchar(60) primary key,
    password_hash varchar(100) not null,
    updated_at    timestamptz  not null default now()
);

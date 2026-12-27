#!/bin/sh
# Gives each service its own database and login. Running it again is safe and resets the passwords.
# Reads PGHOST, PGUSER and PGPASSWORD for the main account, and one password per service.
set -eu

create() {
  psql --quiet --set ON_ERROR_STOP=1 --set name="$1" --set password="$2" --dbname postgres <<'SQL'
select format('create role %I login', :'name')
where not exists (select 1 from pg_roles where rolname = :'name') \gexec
alter role :"name" password :'password';
grant :"name" to current_user;
select format('create database %I owner %I', :'name', :'name')
where not exists (select 1 from pg_database where datname = :'name') \gexec
revoke all on database :"name" from public;
SQL
  echo "Database $1 is ready."
}

create identity "$IDENTITY_DB_PASSWORD"
create content "$CONTENT_DB_PASSWORD"
create engagement "$ENGAGEMENT_DB_PASSWORD"

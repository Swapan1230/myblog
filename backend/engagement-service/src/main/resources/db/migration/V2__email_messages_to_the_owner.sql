alter table messages add column emailed_at timestamptz;
create index messages_to_email on messages (created_at) where emailed_at is null;

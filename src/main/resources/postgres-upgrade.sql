-- Hibernate adds columns but never drops them, and these old ones are NOT NULL, so inserts would fail.
alter table if exists app_user drop column if exists history, drop column if exists on_time_pct;
alter table if exists post drop column if exists base_saves;

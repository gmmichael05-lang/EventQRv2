-- An attendee can hold several certificates for one event: one per type.
alter table certificate drop constraint certificate_registration_id_key;
alter table certificate add constraint certificate_registration_type_key unique (registration_id, certificate_type);

-- The organizer and the event's marshals can read the code back if it is forgotten.
alter table event_secret_code add column code_plain varchar(12);

-- The pause log stays append-only, except while the organizer removes the whole event it belongs to.
create or replace function reject_log_change() returns trigger language plpgsql set search_path = '' as $$
begin
    if tg_op = 'DELETE' and current_setting('eventqr.removing_event', true) = 'on' then
        return old;
    end if;
    raise exception 'pause_activity_log is append-only';
end $$;

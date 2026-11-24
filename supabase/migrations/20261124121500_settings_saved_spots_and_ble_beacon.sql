-- Migration: User Settings, Saved Pickup Spots, and Ephemeral Rotating BLE Beacons
-- Target: TrikeTrack-GCH (follows 20261123001000_rls_realtime_and_earnings.sql)

-- 1. User settings table (persists Passenger & Rider Profile toggles)
create table if not exists public.user_settings (
    user_id uuid primary key references public.profiles (id) on delete cascade,
    -- Passenger settings (Profile -> CONNECTION & ALERTS)
    use_sms_offline boolean not null default true,
    ble_nearby_alert boolean not null default false,
    notifications_enabled boolean not null default true,
    -- Rider settings (Profile -> WHILE ON DUTY)
    share_live_location boolean not null default true,
    ble_beacon_enabled boolean not null default true,
    request_sound_alerts boolean not null default true,
    updated_at timestamptz not null default now()
);

create or replace function public.touch_user_settings_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    new.updated_at := now();
    return new;
end;
$$;

drop trigger if exists user_settings_touch_updated_at on public.user_settings;
create trigger user_settings_touch_updated_at
    before update on public.user_settings
    for each row execute function public.touch_user_settings_updated_at();

create or replace function private.handle_new_profile_settings()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.user_settings (user_id)
    values (new.id)
    on conflict (user_id) do nothing;
    return new;
end;
$$;

revoke all on function private.handle_new_profile_settings() from public, anon, authenticated;

drop trigger if exists on_profile_created_settings on public.profiles;
create trigger on_profile_created_settings
    after insert on public.profiles
    for each row execute function private.handle_new_profile_settings();

insert into public.user_settings (user_id)
select p.id
from public.profiles p
on conflict (user_id) do nothing;

alter table public.user_settings enable row level security;

revoke all on public.user_settings from anon, authenticated;
grant select, insert, update on public.user_settings to authenticated;

drop policy if exists user_settings_select_self on public.user_settings;
create policy user_settings_select_self
    on public.user_settings
    for select
    to authenticated
    using (user_id = (select auth.uid()) or public.is_admin());

drop policy if exists user_settings_insert_self on public.user_settings;
create policy user_settings_insert_self
    on public.user_settings
    for insert
    to authenticated
    with check (user_id = (select auth.uid()));

drop policy if exists user_settings_update_self on public.user_settings;
create policy user_settings_update_self
    on public.user_settings
    for update
    to authenticated
    using (user_id = (select auth.uid()))
    with check (user_id = (select auth.uid()));

-- 2. Saved pickup spots table (Passenger Profile -> Saved pickup spots)
create table if not exists public.saved_spots (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles (id) on delete cascade,
    label text not null check (length(btrim(label)) between 1 and 60),
    address_note text,
    lat double precision not null,
    lng double precision not null,
    is_default boolean not null default false,
    created_at timestamptz not null default now()
);

create index if not exists saved_spots_user_created_idx
    on public.saved_spots (user_id, created_at desc);

create unique index if not exists saved_spots_one_default_per_user
    on public.saved_spots (user_id)
    where is_default;

alter table public.saved_spots enable row level security;

revoke all on public.saved_spots from anon, authenticated;
grant select, insert, update, delete on public.saved_spots to authenticated;

drop policy if exists saved_spots_select_self on public.saved_spots;
create policy saved_spots_select_self
    on public.saved_spots
    for select
    to authenticated
    using (user_id = (select auth.uid()));

drop policy if exists saved_spots_insert_self on public.saved_spots;
create policy saved_spots_insert_self
    on public.saved_spots
    for insert
    to authenticated
    with check (user_id = (select auth.uid()));

drop policy if exists saved_spots_update_self on public.saved_spots;
create policy saved_spots_update_self
    on public.saved_spots
    for update
    to authenticated
    using (user_id = (select auth.uid()))
    with check (user_id = (select auth.uid()));

drop policy if exists saved_spots_delete_self on public.saved_spots;
create policy saved_spots_delete_self
    on public.saved_spots
    for delete
    to authenticated
    using (user_id = (select auth.uid()));

-- 3. Ephemeral rotating BLE beacons (isolated from public_rider_cards, never derived from UUID)
create table if not exists public.rider_beacons (
    rider_id uuid primary key references public.riders (id) on delete cascade,
    beacon_token text not null unique,
    expires_at timestamptz not null,
    updated_at timestamptz not null default now()
);

create index if not exists rider_beacons_active_idx
    on public.rider_beacons (beacon_token, expires_at);

alter table public.rider_beacons enable row level security;

-- Only the rider themselves can read their own active beacon token; mutations go through RPCs
revoke all on public.rider_beacons from anon, authenticated;
grant select on public.rider_beacons to authenticated;

drop policy if exists rider_beacons_select_self on public.rider_beacons;
create policy rider_beacons_select_self
    on public.rider_beacons
    for select
    to authenticated
    using (rider_id = (select auth.uid()));

-- Generates a fresh random 8-char hex token (4 random bytes) each duty session / rotation
create or replace function public.rotate_rider_beacon(p_ttl_minutes integer default 30)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := auth.uid();
    v_ttl integer := least(greatest(coalesce(p_ttl_minutes, 30), 5), 120);
    v_token text;
    v_expires timestamptz := now() + make_interval(mins => v_ttl);
begin
    if v_uid is null or not exists (
        select 1 from public.riders r
        where r.id = v_uid and r.verified and r.on_duty
    ) then
        raise exception 'A verified rider on duty is required';
    end if;

    v_token := upper(encode(extensions.gen_random_bytes(4), 'hex'));

    insert into public.rider_beacons (rider_id, beacon_token, expires_at, updated_at)
    values (v_uid, v_token, v_expires, now())
    on conflict (rider_id) do update
        set beacon_token = excluded.beacon_token,
            expires_at = excluded.expires_at,
            updated_at = now();

    return jsonb_build_object(
        'beacon_token', v_token,
        'expires_at', v_expires
    );
end;
$$;

-- Clears the rider's active beacon when going off duty or turning off BLE beacon
create or replace function public.clear_rider_beacon()
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
    delete from public.rider_beacons
    where rider_id = auth.uid();
end;
$$;

-- Resolves an over-the-air BLE token to minimal nearby-alert metadata (never returns rider_id)
create or replace function public.lookup_rider_by_beacon(p_beacon_token text)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
    v_uid uuid := auth.uid();
    v_result jsonb;
begin
    if v_uid is null then
        raise exception 'Authentication is required';
    end if;

    select jsonb_build_object(
        'plate', r.plate,
        'body_no', r.body_no,
        'available', not exists (
            select 1
            from public.rides a
            where a.rider_id = r.id
              and a.status in ('accepted'::public.ride_status, 'arrived'::public.ride_status, 'picked_up'::public.ride_status)
        )
    )
    into v_result
    from public.rider_beacons b
    join public.riders r on r.id = b.rider_id
    where b.beacon_token = upper(btrim(p_beacon_token))
      and b.expires_at > now()
      and r.verified
      and r.on_duty
    limit 1;

    return v_result;
end;
$$;

revoke all on function public.touch_user_settings_updated_at() from public, anon, authenticated;
revoke all on function public.rotate_rider_beacon(integer) from public, anon, authenticated;
revoke all on function public.clear_rider_beacon() from public, anon, authenticated;
revoke all on function public.lookup_rider_by_beacon(text) from public, anon, authenticated;

grant execute on function public.rotate_rider_beacon(integer) to authenticated;
grant execute on function public.clear_rider_beacon() to authenticated;
grant execute on function public.lookup_rider_by_beacon(text) to authenticated;
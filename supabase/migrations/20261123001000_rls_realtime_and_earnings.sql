-- Delta Migration: Reconciled against 20261123000000_prod_baseline.sql
-- Adds:
--   1. Non-recursive cross-participant RLS on profiles & riders (preserving admin access)
--   2. Column-level protection so users cannot self-edit profiles.role or profiles.discount
--   3. security_invoker = true on public_rider_cards (clears Supabase advisor warning)
--   4. Supabase Realtime publication + REPLICA IDENTITY FULL for rides and riders
--   5. Indexes for passenger/rider history and completed-ride earnings
--   6. get_rider_earnings_summary(p_period, p_reference_date) using prod day_key & duty_sessions

-- 1. Private schema + non-recursive SECURITY DEFINER RLS helpers
create schema if not exists private;
revoke all on schema private from public, anon, authenticated;

create or replace function private.can_view_profile(p_target_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select
        auth.uid() is not null
        and (
            p_target_id = auth.uid()
            or public.is_admin()
            -- Passenger <-> assigned rider on any shared ride (active or history)
            or exists (
                select 1
                from public.rides r
                where (r.passenger_id = auth.uid() and r.rider_id = p_target_id)
                   or (r.rider_id = auth.uid() and r.passenger_id = p_target_id)
            )
            -- Verified on-duty rider viewing passenger name on live unexpired requests
            or exists (
                select 1
                from public.rides r
                join public.riders me on me.id = auth.uid()
                where r.passenger_id = p_target_id
                  and r.status = 'requested'::public.ride_status
                  and r.rider_id is null
                  and r.expires_at > now()
                  and me.verified
                  and me.on_duty
            )
            -- Authenticated users viewing verified on-duty riders (radar/map display)
            or exists (
                select 1
                from public.riders r
                where r.id = p_target_id
                  and r.verified
                  and r.on_duty
            )
        );
$$;

create or replace function private.can_view_rider(p_rider_id uuid)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select
        auth.uid() is not null
        and (
            p_rider_id = auth.uid()
            or public.is_admin()
            -- Passenger viewing assigned rider's plate, body_no, and live coordinates (active or history)
            or exists (
                select 1
                from public.rides r
                where r.passenger_id = auth.uid()
                  and r.rider_id = p_rider_id
            )
            -- Authenticated users viewing verified on-duty riders
            or exists (
                select 1
                from public.riders r
                where r.id = p_rider_id
                  and r.verified
                  and r.on_duty
            )
        );
$$;

grant usage on schema private to authenticated;
revoke all on function private.can_view_profile(uuid) from public, anon, authenticated;
revoke all on function private.can_view_rider(uuid) from public, anon, authenticated;
grant execute on function private.can_view_profile(uuid) to authenticated;
grant execute on function private.can_view_rider(uuid) to authenticated;

drop policy if exists profiles_read on public.profiles;
create policy profiles_read
    on public.profiles
    for select
    to authenticated
    using (private.can_view_profile(id));

drop policy if exists riders_read on public.riders;
create policy riders_read
    on public.riders
    for select
    to authenticated
    using (private.can_view_rider(id));

-- 2. Prevent users from escalating their own profiles.role or profiles.discount
revoke update on public.profiles from authenticated;
grant update (full_name, phone) on public.profiles to authenticated;

-- 3. Make public_rider_cards respect caller RLS (fixes SECURITY DEFINER view advisor)
alter view public.public_rider_cards set (security_invoker = true);

-- 4. Enable Supabase Realtime for rides and riders (idempotent)
alter table public.rides replica identity full;
alter table public.riders replica identity full;

do $$
begin
    if exists (select 1 from pg_publication where pubname = 'supabase_realtime') then
        if not exists (
            select 1
            from pg_publication_tables
            where pubname = 'supabase_realtime'
              and schemaname = 'public'
              and tablename = 'rides'
        ) then
            alter publication supabase_realtime add table public.rides;
        end if;

        if not exists (
            select 1
            from pg_publication_tables
            where pubname = 'supabase_realtime'
              and schemaname = 'public'
              and tablename = 'riders'
        ) then
            alter publication supabase_realtime add table public.riders;
        end if;
    end if;
end;
$$;

-- 5. Indexes for passenger/rider history and earnings queries
create index if not exists rides_passenger_requested_idx
    on public.rides (passenger_id, requested_at desc);

create index if not exists rides_rider_day_completed_idx
    on public.rides (rider_id, day_key desc, completed_at desc)
    where status = 'completed'::public.ride_status and rider_id is not null;

create index if not exists duty_sessions_rider_started_idx
    on public.duty_sessions (rider_id, started_at desc);

-- 6. Server-side Rider Earnings Summary RPC (uses prod day_key & duty_sessions)
create or replace function public.get_rider_earnings_summary(
    p_period text default 'today',
    p_reference_date date default public.day_key(now())
)
returns jsonb
language plpgsql
stable
set search_path = ''
as $$
declare
    v_uid uuid := auth.uid();
    v_ref_date date := coalesce(p_reference_date, public.day_key(now()));
    v_start_date date;
    v_end_date date;
    v_trips integer := 0;
    v_passengers integer := 0;
    v_heavy_trips integer := 0;
    v_fares integer := 0;
    v_surcharges integer := 0;
    v_platform_fees integer := 0;
    v_gross integer := 0;
    v_net integer := 0;
    v_online_seconds integer := 0;
    v_items jsonb := '[]'::jsonb;
begin
    if v_uid is null or not exists (
        select 1 from public.profiles p where p.id = v_uid and p.role = 'rider'::public.user_role
    ) then
        raise exception 'A rider account is required';
    end if;

    if p_period = 'today' then
        v_start_date := v_ref_date;
        v_end_date := v_ref_date;
    elsif p_period = 'weekly' then
        -- ISO week starting Monday
        v_start_date := date_trunc('week', v_ref_date::timestamp)::date;
        v_end_date := v_start_date + 6;
    elsif p_period = 'monthly' then
        v_start_date := date_trunc('month', v_ref_date::timestamp)::date;
        v_end_date := (v_start_date + interval '1 month' - interval '1 day')::date;
    else
        raise exception 'Unsupported period. Use today, weekly, or monthly';
    end if;

    select
        count(*)::integer,
        coalesce(sum(r.passengers), 0)::integer,
        count(*) filter (where r.heavy_load)::integer,
        coalesce(sum(r.fare_base), 0)::integer,
        coalesce(sum(r.surcharge), 0)::integer,
        coalesce(sum(r.platform_fee), 0)::integer,
        coalesce(sum(r.total), 0)::integer,
        coalesce(sum(r.total - r.platform_fee), 0)::integer
    into
        v_trips,
        v_passengers,
        v_heavy_trips,
        v_fares,
        v_surcharges,
        v_platform_fees,
        v_gross,
        v_net
    from public.rides r
    where r.rider_id = v_uid
      and r.status = 'completed'::public.ride_status
      and r.day_key between v_start_date and v_end_date;

    select coalesce(
        sum(extract(epoch from (coalesce(ds.ended_at, now()) - ds.started_at))),
        0
    )::integer
    into v_online_seconds
    from public.duty_sessions ds
    where ds.rider_id = v_uid
      and public.day_key(ds.started_at) between v_start_date and v_end_date;

    if p_period = 'today' then
        select coalesce(
            jsonb_agg(
                jsonb_build_object(
                    'ride_id', r.id,
                    'completed_at', coalesce(r.completed_at, r.requested_at),
                    'passengers', r.passengers,
                    'heavy_load', r.heavy_load,
                    'total', r.total,
                    'net', (r.total - r.platform_fee)
                )
                order by coalesce(r.completed_at, r.requested_at) desc
            ),
            '[]'::jsonb
        )
        into v_items
        from public.rides r
        where r.rider_id = v_uid
          and r.status = 'completed'::public.ride_status
          and r.day_key = v_start_date;
    else
        select coalesce(
            jsonb_agg(
                jsonb_build_object(
                    'day', d.day_key,
                    'trips', d.trips,
                    'passengers', d.passengers,
                    'heavy_trips', d.heavy_trips,
                    'gross', d.gross,
                    'net', d.net
                )
                order by d.day_key desc
            ),
            '[]'::jsonb
        )
        into v_items
        from public.rider_daily_earnings d
        where d.rider_id = v_uid
          and d.day_key between v_start_date and v_end_date;
    end if;

    return jsonb_build_object(
        'period', p_period,
        'start_date', v_start_date,
        'end_date', v_end_date,
        'trips', v_trips,
        'passengers', v_passengers,
        'heavy_trips', v_heavy_trips,
        'fares', v_fares,
        'surcharges', v_surcharges,
        'platform_fees', v_platform_fees,
        'gross', v_gross,
        'net', v_net,
        'online_seconds', v_online_seconds,
        'avg_per_trip', case when v_trips > 0 then round(v_gross::numeric / v_trips) else 0 end,
        'items', v_items
    );
end;
$$;

revoke all on function public.get_rider_earnings_summary(text, date) from public, anon, authenticated;
grant execute on function public.get_rider_earnings_summary(text, date) to authenticated;
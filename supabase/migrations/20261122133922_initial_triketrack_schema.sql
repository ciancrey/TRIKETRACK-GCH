create schema if not exists private;
revoke all on schema private from public, anon, authenticated;

create table public.profiles (
    id uuid primary key references auth.users (id) on delete cascade,
    role text not null check (role in ('passenger', 'rider')),
    full_name text not null check (length(btrim(full_name)) > 0),
    phone text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table public.riders (
    id uuid primary key references public.profiles (id) on delete cascade,
    plate text,
    body_no text,
    photo_url text,
    verified boolean not null default false,
    is_on_duty boolean not null default false,
    current_lat double precision,
    current_lng double precision,
    location_updated_at timestamptz,
    created_at timestamptz not null default now(),
    constraint riders_location_pair check (
        (current_lat is null and current_lng is null)
        or (current_lat is not null and current_lng is not null)
    )
);

create table public.rides (
    id uuid primary key default gen_random_uuid(),
    passenger_id uuid not null references public.profiles (id),
    rider_id uuid references public.riders (id),
    passengers integer not null check (passengers between 1 and 4),
    trip_type text not null default 'regular' check (trip_type = 'regular'),
    heavy_load boolean not null default false,
    status text not null default 'requested'
        check (status in (
            'requested',
            'accepted',
            'arrived',
            'picked_up',
            'completed',
            'cancelled',
            'no_rider',
            'no_show'
        )),
    fare_base integer generated always as (passengers * 15) stored,
    surcharge integer generated always as (0) stored,
    platform_fee integer generated always as (0) stored,
    total integer generated always as (passengers * 15) stored,
    pickup_lat double precision not null,
    pickup_lng double precision not null,
    drop_lat double precision not null,
    drop_lng double precision not null,
    requested_at timestamptz not null default now(),
    accepted_at timestamptz,
    arrived_at timestamptz,
    picked_up_at timestamptz,
    completed_at timestamptz,
    cancelled_at timestamptz,
    expires_at timestamptz not null default (now() + interval '2 minutes'),
    created_at timestamptz not null default now(),
    constraint rides_campus_pickup check (
        (round(pickup_lat::numeric, 4) = 13.7568 and round(pickup_lng::numeric, 4) = 121.0555)
        or (round(pickup_lat::numeric, 4) = 13.7572 and round(pickup_lng::numeric, 4) = 121.0562)
        or (round(pickup_lat::numeric, 4) = 13.7549 and round(pickup_lng::numeric, 4) = 121.0583)
    ),
    constraint rides_campus_dropoff check (
        round(drop_lat::numeric, 4) = 13.7549
        and round(drop_lng::numeric, 4) = 121.0583
    ),
    constraint rides_assignment_consistency check (
        (status = 'requested' and rider_id is null)
        or (status <> 'requested')
    )
);

create unique index rides_one_active_per_passenger
    on public.rides (passenger_id)
    where status in ('requested', 'accepted', 'arrived', 'picked_up');

create index rides_status_expiry_idx
    on public.rides (status, expires_at)
    where status = 'requested';

create index rides_passenger_requested_idx
    on public.rides (passenger_id, requested_at desc);

create index rides_rider_requested_idx
    on public.rides (rider_id, requested_at desc)
    where rider_id is not null;

create function private.handle_new_auth_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_role text;
    v_name text;
begin
    v_role := case
        when new.raw_user_meta_data ->> 'role' = 'rider' then 'rider'
        else 'passenger'
    end;
    v_name := coalesce(
        nullif(btrim(new.raw_user_meta_data ->> 'full_name'), ''),
        nullif(new.phone, ''),
        nullif(new.email, ''),
        'New user'
    );

    insert into public.profiles (id, role, full_name, phone)
    values (new.id, v_role, v_name, nullif(new.phone, ''));

    if v_role = 'rider' then
        insert into public.riders (id) values (new.id);
    end if;

    return new;
end;
$$;

revoke all on function private.handle_new_auth_user() from public, anon, authenticated;

create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function private.handle_new_auth_user();

create function public.touch_profile_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    new.updated_at := now();
    return new;
end;
$$;

create trigger profiles_touch_updated_at
    before update on public.profiles
    for each row execute function public.touch_profile_updated_at();

create function public.guard_ride_transition()
returns trigger
language plpgsql
set search_path = ''
as $$
declare
    v_actor uuid := auth.uid();
begin
    if new.passenger_id is distinct from old.passenger_id
        or new.passengers is distinct from old.passengers
        or new.trip_type is distinct from old.trip_type
        or new.heavy_load is distinct from old.heavy_load
        or new.pickup_lat is distinct from old.pickup_lat
        or new.pickup_lng is distinct from old.pickup_lng
        or new.drop_lat is distinct from old.drop_lat
        or new.drop_lng is distinct from old.drop_lng
        or new.expires_at is distinct from old.expires_at then
        raise exception 'Ride request details cannot be changed';
    end if;

    if old.status = 'requested' and new.status = 'accepted' then
        if v_actor is null or new.rider_id is distinct from v_actor then
            raise exception 'Only the accepting rider may claim this ride';
        end if;
        if old.expires_at <= now() then
            raise exception 'Ride request has expired';
        end if;
        if not exists (
            select 1
            from public.riders r
            where r.id = v_actor
              and r.verified
              and r.is_on_duty
        ) then
            raise exception 'A verified rider on duty is required';
        end if;
        new.accepted_at := now();
    elsif old.status in ('requested', 'accepted')
        and new.status = 'cancelled'
        and v_actor = old.passenger_id then
        if new.rider_id is distinct from old.rider_id then
            raise exception 'Ride assignment cannot be changed';
        end if;
        new.cancelled_at := now();
    elsif old.status = 'requested'
        and new.status = 'no_rider'
        and v_actor = old.passenger_id
        and old.expires_at <= now() then
        new.rider_id := null;
    elsif old.status = 'accepted'
        and new.status = 'arrived'
        and v_actor = old.rider_id then
        new.arrived_at := now();
    elsif old.status = 'arrived'
        and new.status = 'picked_up'
        and v_actor = old.rider_id then
        new.picked_up_at := now();
    elsif old.status = 'arrived'
        and new.status = 'no_show'
        and v_actor = old.rider_id then
        null;
    elsif old.status = 'picked_up'
        and new.status = 'completed'
        and v_actor = old.rider_id then
        new.completed_at := now();
    else
        raise exception 'Invalid ride status transition';
    end if;

    return new;
end;
$$;

create trigger rides_guard_transition
    before update on public.rides
    for each row execute function public.guard_ride_transition();

alter table public.profiles enable row level security;
alter table public.riders enable row level security;
alter table public.rides enable row level security;

revoke all on public.profiles, public.riders, public.rides from anon, authenticated;
grant usage on schema public to authenticated;
grant select on public.profiles, public.riders, public.rides to authenticated;

grant update (phone) on public.profiles to authenticated;
grant insert (id, plate, photo_url) on public.riders to authenticated;
grant update (plate, photo_url, is_on_duty, current_lat, current_lng, location_updated_at)
    on public.riders to authenticated;
grant insert (
    passenger_id,
    passengers,
    trip_type,
    heavy_load,
    pickup_lat,
    pickup_lng,
    drop_lat,
    drop_lng
) on public.rides to authenticated;
grant update (status, rider_id) on public.rides to authenticated;

create policy profiles_select_self
    on public.profiles
    for select
    to authenticated
    using (id = (select auth.uid()));

create policy profiles_update_phone_self
    on public.profiles
    for update
    to authenticated
    using (id = (select auth.uid()))
    with check (id = (select auth.uid()));

create policy riders_select_self
    on public.riders
    for select
    to authenticated
    using (id = (select auth.uid()));

create policy riders_insert_self
    on public.riders
    for insert
    to authenticated
    with check (
        id = (select auth.uid())
        and verified = false
        and is_on_duty = false
        and exists (
            select 1
            from public.profiles p
            where p.id = (select auth.uid())
              and p.role = 'rider'
        )
    );

create policy riders_update_self
    on public.riders
    for update
    to authenticated
    using (id = (select auth.uid()))
    with check (
        id = (select auth.uid())
        and (not is_on_duty or verified)
    );

create policy rides_select_passenger_assigned_or_available
    on public.rides
    for select
    to authenticated
    using (
        passenger_id = (select auth.uid())
        or rider_id = (select auth.uid())
        or (
            status = 'requested'
            and rider_id is null
            and exists (
                select 1
                from public.riders r
                where r.id = (select auth.uid())
                  and r.verified
                  and r.is_on_duty
            )
        )
    );

create policy rides_insert_passenger_request
    on public.rides
    for insert
    to authenticated
    with check (
        passenger_id = (select auth.uid())
        and rider_id is null
        and status = 'requested'
        and exists (
            select 1
            from public.profiles p
            where p.id = (select auth.uid())
              and p.role = 'passenger'
        )
    );

create policy rides_update_participant_or_available_rider
    on public.rides
    for update
    to authenticated
    using (
        (passenger_id = (select auth.uid()) and status in ('requested', 'accepted'))
        or (rider_id = (select auth.uid()) and status in ('accepted', 'arrived', 'picked_up'))
        or (
            status = 'requested'
            and rider_id is null
            and exists (
                select 1
                from public.riders r
                where r.id = (select auth.uid())
                  and r.verified
                  and r.is_on_duty
            )
        )
    )
    with check (
        (passenger_id = (select auth.uid()) and status in ('cancelled', 'no_rider'))
        or (
            rider_id = (select auth.uid())
            and status in ('accepted', 'arrived', 'picked_up', 'completed', 'no_show')
        )
    );

create function public.rider_submit_details(p_plate text, p_photo text default null)
returns void
language plpgsql
set search_path = ''
as $$
declare
    v_uid uuid := auth.uid();
begin
    if v_uid is null or not exists (
        select 1 from public.profiles p where p.id = v_uid and p.role = 'rider'
    ) then
        raise exception 'A rider account is required';
    end if;
    if nullif(btrim(p_plate), '') is null then
        raise exception 'Plate number is required';
    end if;

    insert into public.riders (id, plate, photo_url)
    values (v_uid, btrim(p_plate), p_photo)
    on conflict (id) do update
        set plate = excluded.plate,
            photo_url = excluded.photo_url;
end;
$$;

create function public.request_ride(
    p_pickup_lng double precision,
    p_pickup_lat double precision,
    p_drop_lng double precision,
    p_drop_lat double precision,
    p_passengers integer,
    p_trip text,
    p_heavy boolean
)
returns public.rides
language plpgsql
set search_path = ''
as $$
declare
    v_uid uuid := auth.uid();
    v_ride public.rides;
begin
    if v_uid is null or not exists (
        select 1 from public.profiles p where p.id = v_uid and p.role = 'passenger'
    ) then
        raise exception 'A passenger account is required';
    end if;
    if p_passengers is null or p_passengers not between 1 and 4 then
        raise exception 'Passenger count must be between 1 and 4';
    end if;
    if p_trip is distinct from 'regular' then
        raise exception 'Unsupported trip type';
    end if;

    insert into public.rides (
        passenger_id,
        passengers,
        trip_type,
        heavy_load,
        pickup_lat,
        pickup_lng,
        drop_lat,
        drop_lng
    )
    values (
        v_uid,
        p_passengers,
        p_trip,
        coalesce(p_heavy, false),
        p_pickup_lat,
        p_pickup_lng,
        p_drop_lat,
        p_drop_lng
    )
    returning * into v_ride;

    return v_ride;
end;
$$;

create function public.accept_ride(p_ride uuid)
returns public.rides
language plpgsql
set search_path = ''
as $$
declare
    v_uid uuid := auth.uid();
    v_ride public.rides;
begin
    if v_uid is null or not exists (
        select 1
        from public.riders r
        where r.id = v_uid
          and r.verified
          and r.is_on_duty
    ) then
        raise exception 'A verified rider on duty is required';
    end if;

    update public.rides
    set status = 'accepted',
        rider_id = v_uid
    where id = p_ride
      and status = 'requested'
      and rider_id is null
      and expires_at > now()
    returning * into v_ride;

    if not found then
        raise exception 'Ride is not available';
    end if;

    return v_ride;
end;
$$;

create function public.transition_ride(p_ride uuid, p_to text)
returns public.rides
language plpgsql
set search_path = ''
as $$
declare
    v_uid uuid := auth.uid();
    v_ride public.rides;
begin
    if v_uid is null then
        raise exception 'Authentication is required';
    end if;

    if p_to = 'cancelled' then
        update public.rides
        set status = 'cancelled'
        where id = p_ride
          and passenger_id = v_uid
          and status in ('requested', 'accepted')
        returning * into v_ride;
    elsif p_to = 'no_rider' then
        update public.rides
        set status = 'no_rider'
        where id = p_ride
          and passenger_id = v_uid
          and status = 'requested'
          and expires_at <= now()
        returning * into v_ride;
    elsif p_to = 'arrived' then
        update public.rides
        set status = 'arrived'
        where id = p_ride
          and rider_id = v_uid
          and status = 'accepted'
        returning * into v_ride;
    elsif p_to = 'picked_up' then
        update public.rides
        set status = 'picked_up'
        where id = p_ride
          and rider_id = v_uid
          and status = 'arrived'
        returning * into v_ride;
    elsif p_to = 'completed' then
        update public.rides
        set status = 'completed'
        where id = p_ride
          and rider_id = v_uid
          and status = 'picked_up'
        returning * into v_ride;
    elsif p_to = 'no_show' then
        update public.rides
        set status = 'no_show'
        where id = p_ride
          and rider_id = v_uid
          and status = 'arrived'
        returning * into v_ride;
    else
        raise exception 'Unsupported ride status';
    end if;

    if not found then
        raise exception 'Ride transition is not allowed';
    end if;

    return v_ride;
end;
$$;

create function public.set_rider_duty(p_on_duty boolean)
returns void
language plpgsql
set search_path = ''
as $$
declare
    v_uid uuid := auth.uid();
begin
    update public.riders
    set is_on_duty = coalesce(p_on_duty, false)
    where id = v_uid
      and (not coalesce(p_on_duty, false) or verified);

    if not found then
        raise exception 'Only a verified rider can go on duty';
    end if;
end;
$$;

create function public.update_rider_position(p_lat double precision, p_lng double precision)
returns void
language plpgsql
set search_path = ''
as $$
declare
    v_uid uuid := auth.uid();
begin
    if p_lat is null or p_lng is null
        or p_lat not between 13.74 and 13.77
        or p_lng not between 121.04 and 121.07 then
        raise exception 'Rider position is outside the service area';
    end if;

    update public.riders
    set current_lat = p_lat,
        current_lng = p_lng,
        location_updated_at = now()
    where id = v_uid
      and verified
      and is_on_duty;

    if not found then
        raise exception 'A verified rider on duty is required';
    end if;
end;
$$;

revoke all on function public.touch_profile_updated_at() from public, anon, authenticated;
revoke all on function public.guard_ride_transition() from public, anon, authenticated;
revoke all on function public.rider_submit_details(text, text) from public, anon, authenticated;
revoke all on function public.request_ride(double precision, double precision, double precision, double precision, integer, text, boolean)
    from public, anon, authenticated;
revoke all on function public.accept_ride(uuid) from public, anon, authenticated;
revoke all on function public.transition_ride(uuid, text) from public, anon, authenticated;
revoke all on function public.set_rider_duty(boolean) from public, anon, authenticated;
revoke all on function public.update_rider_position(double precision, double precision)
    from public, anon, authenticated;

grant execute on function public.rider_submit_details(text, text) to authenticated;
grant execute on function public.request_ride(double precision, double precision, double precision, double precision, integer, text, boolean)
    to authenticated;
grant execute on function public.accept_ride(uuid) to authenticated;
grant execute on function public.transition_ride(uuid, text) to authenticated;
grant execute on function public.set_rider_duty(boolean) to authenticated;
grant execute on function public.update_rider_position(double precision, double precision)
    to authenticated;
-- Migration: Expand service scope to all of Batangas City + distance-based fare calculation
-- Target: TrikeTrack-GCH (follows 20261124121500_settings_saved_spots_and_ble_beacon.sql)

-- 1. Add Batangas City service area polygon to public.geofence
insert into public.geofence (id, area)
values (
    'batangas_city_v1',
    st_geogfromtext(
        'SRID=4326;POLYGON((' ||
        '121.0000 13.6800, ' ||
        '121.1700 13.6800, ' ||
        '121.1700 13.8600, ' ||
        '121.0000 13.8600, ' ||
        '121.0000 13.6800' ||
        '))'
    )
)
on conflict (id) do update
    set area = excluded.area;

create or replace function public.inside_batangas_city(p public.geography)
returns boolean
language sql
stable
security definer
set search_path = 'public'
as $$
    select exists (
        select 1
        from public.geofence
        where id = 'batangas_city_v1'
          and st_covers(area, p)
    );
$$;

-- Keep inside_gch() pointing to the expanded Batangas City geofence for backwards compatibility
create or replace function public.inside_gch(p public.geography)
returns boolean
language sql
stable
security definer
set search_path = 'public'
as $$
    select public.inside_batangas_city(p);
$$;

-- 2. Store computed trip distance on public.rides
alter table public.rides
    add column if not exists distance_meters integer not null default 0;

-- 3. Distance-based fare calculator
-- Regular: PHP 15 base (PHP 12 student/senior) for first 2 km + PHP 5 per additional km (or fraction) per passenger
-- Special: PHP 80 base for first 2 km + PHP 10 per additional km (1 to 3 passengers)
-- Heavy load surcharge: +PHP 9
create or replace function public.calc_fare_distance(
    p_distance_m integer,
    p_pax integer,
    p_type public.trip_type,
    p_heavy boolean,
    p_discount public.discount_type,
    out base integer,
    out surcharge integer,
    out total integer
)
returns record
language plpgsql
immutable
as $$
declare
    v_extra_km integer;
    v_per_pax integer;
begin
    if p_pax < 1 or p_pax > 4 then
        raise exception 'passengers must be 1 to 4';
    end if;

    v_extra_km := greatest(0, ceil((coalesce(p_distance_m, 0) - 2000)::numeric / 1000.0))::integer;

    if p_type = 'special' then
        if p_pax > 3 then
            raise exception 'special trips allow 1 to 3 passengers';
        end if;
        base := 80 + (v_extra_km * 10);
    else
        v_per_pax := (case when p_discount = 'student_senior' then 12 else 15 end) + (v_extra_km * 5);
        base := p_pax * v_per_pax;
    end if;

    surcharge := case when coalesce(p_heavy, false) then 9 else 0 end;
    total := base + surcharge;
end;
$$;

-- 4. Backend fare quote RPC for RequestRideScreen (uses caller's real discount & PostGIS distance)
create or replace function public.quote_fare(
    p_pickup_lng double precision,
    p_pickup_lat double precision,
    p_drop_lng double precision,
    p_drop_lat double precision,
    p_passengers integer,
    p_trip public.trip_type default 'regular',
    p_heavy boolean default false
)
returns jsonb
language plpgsql
stable
security definer
set search_path = 'public'
as $$
declare
    v_uid uuid := auth.uid();
    v_discount public.discount_type := 'none';
    v_pickup public.geography := st_setsrid(st_makepoint(p_pickup_lng, p_pickup_lat), 4326)::public.geography;
    v_drop public.geography := st_setsrid(st_makepoint(p_drop_lng, p_drop_lat), 4326)::public.geography;
    v_dist_m integer;
    v_in_area boolean;
    f record;
begin
    if v_uid is null then
        raise exception 'Authentication is required';
    end if;

    select coalesce(p.discount, 'none'::public.discount_type)
    into v_discount
    from public.profiles p
    where p.id = v_uid;

    v_in_area := inside_batangas_city(v_pickup) and inside_batangas_city(v_drop);
    v_dist_m := round(st_distance(v_pickup, v_drop))::integer;
    select * into f from calc_fare_distance(v_dist_m, p_passengers, p_trip, p_heavy, v_discount);

    return jsonb_build_object(
        'distance_meters', v_dist_m,
        'base', f.base,
        'surcharge', f.surcharge,
        'platform_fee', 2,
        'total', f.total,
        'inside_service_area', v_in_area
    );
end;
$$;

-- 5. Update request_ride to enforce Batangas City geofence and distance-based fares
create or replace function public.request_ride(
    p_pickup_lng double precision,
    p_pickup_lat double precision,
    p_drop_lng double precision,
    p_drop_lat double precision,
    p_passengers integer,
    p_trip public.trip_type,
    p_heavy boolean
)
returns uuid
language plpgsql
security definer
set search_path = 'public'
as $$
declare
    uid uuid := auth.uid();
    v_prof public.profiles;
    v_pickup public.geography := st_setsrid(st_makepoint(p_pickup_lng, p_pickup_lat), 4326)::public.geography;
    v_drop   public.geography := st_setsrid(st_makepoint(p_drop_lng, p_drop_lat), 4326)::public.geography;
    v_dist_m integer;
    f record;
    v_id uuid;
begin
    select * into v_prof from public.profiles where id = uid;
    if v_prof.role <> 'passenger' then
        raise exception 'passengers only';
    end if;
    if not inside_batangas_city(v_pickup) then
        raise exception 'pickup is outside Batangas City';
    end if;
    if not inside_batangas_city(v_drop) then
        raise exception 'drop-off is outside Batangas City';
    end if;

    v_dist_m := round(st_distance(v_pickup, v_drop))::integer;
    select * into f from calc_fare_distance(v_dist_m, p_passengers, p_trip, p_heavy, v_prof.discount);

    insert into public.rides (
        passenger_id, passengers, trip_type, heavy_load,
        pickup, dropoff, pickup_lat, pickup_lng, drop_lat, drop_lng,
        distance_meters, fare_base, surcharge, platform_fee, total,
        expires_at, day_key
    )
    values (
        uid, p_passengers, p_trip, coalesce(p_heavy, false),
        v_pickup, v_drop, p_pickup_lat, p_pickup_lng, p_drop_lat, p_drop_lng,
        v_dist_m, f.base, f.surcharge, 2, f.total,
        now() + interval '15 seconds', day_key(now())
    )
    returning id into v_id;

    return v_id;
exception when unique_violation then
    raise exception 'you already have an active ride';
end;
$$;

-- 6. Expand default nearby matching radius to 3 km for Batangas City riders
create or replace function public.pending_requests_near_me(p_radius_m integer default 3000)
returns setof public.rides
language sql
stable
security definer
set search_path = 'public'
as $$
    select r.* from public.rides r
    join public.riders me on me.id = auth.uid() and me.verified and me.on_duty
    where r.status = 'requested'
      and r.expires_at > now()
      and me.last_position is not null
      and st_dwithin(r.pickup, me.last_position, p_radius_m)
      and not exists (
          select 1 from public.rides a
          where a.rider_id = me.id
            and a.status in ('accepted', 'arrived', 'picked_up')
      )
    order by r.requested_at;
$$;

revoke all on function public.inside_batangas_city(public.geography) from public, anon, authenticated;
revoke all on function public.quote_fare(double precision, double precision, double precision, double precision, integer, public.trip_type, boolean) from public, anon, authenticated;
grant execute on function public.quote_fare(double precision, double precision, double precision, double precision, integer, public.trip_type, boolean) to authenticated;
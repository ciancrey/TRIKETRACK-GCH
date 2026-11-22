--
-- PostgreSQL database dump
--

\restrict vmkplFyWQLCu908CDrd2diK7w7ekpfvnbbyHDjVHa7Vs1knJr6gzrO2EcQNodTd

-- Dumped from database version 17.12
-- Dumped by pg_dump version 18.6

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: public; Type: SCHEMA; Schema: -; Owner: -
--

CREATE SCHEMA public;


--
-- Name: SCHEMA public; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON SCHEMA public IS 'standard public schema';


--
-- Name: discount_type; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.discount_type AS ENUM (
    'none',
    'student_senior'
);


--
-- Name: ride_status; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.ride_status AS ENUM (
    'requested',
    'accepted',
    'arrived',
    'picked_up',
    'completed',
    'cancelled',
    'no_rider',
    'no_show'
);


--
-- Name: trip_type; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.trip_type AS ENUM (
    'regular',
    'special'
);


--
-- Name: user_role; Type: TYPE; Schema: public; Owner: -
--

CREATE TYPE public.user_role AS ENUM (
    'passenger',
    'rider',
    'admin'
);


--
-- Name: accept_ride(uuid); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.accept_ride(p_ride uuid) RETURNS boolean
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
declare
  uid uuid := auth.uid();
  n int;
begin
  if not exists (
    select 1 from riders where id = uid and verified and on_duty
  ) then
    return false;
  end if;

  update rides
     set rider_id = uid,
         status = 'accepted',
         accepted_at = now()
   where id = p_ride
     and status = 'requested'
     and rider_id is null
     and expires_at > now()
     and not exists (
       select 1 from rides r2
        where r2.rider_id = uid
          and r2.status in ('accepted','arrived','picked_up')
     );

  get diagnostics n = row_count;
  return n = 1;
exception when unique_violation then
  return false;
end $$;


--
-- Name: admin_set_discount(uuid, public.discount_type); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.admin_set_discount(p_profile uuid, p_discount public.discount_type) RETURNS void
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
begin
  if not is_admin() then raise exception 'admin only'; end if;
  update profiles set discount = p_discount where id = p_profile;
end $$;


--
-- Name: admin_verify_rider(uuid, text, text, text); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.admin_verify_rider(p_rider uuid, p_body_no text, p_plate text, p_license text) RETURNS void
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
begin
  if not is_admin() then raise exception 'admin only'; end if;
  update riders set verified = true, body_no = p_body_no, plate = p_plate where id = p_rider;
  insert into rider_private (rider_id, license_no) values (p_rider, p_license)
  on conflict (rider_id) do update set license_no = excluded.license_no;
end $$;


--
-- Name: calc_fare(integer, public.trip_type, boolean, public.discount_type); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.calc_fare(p_pax integer, p_type public.trip_type, p_heavy boolean, p_discount public.discount_type, OUT base integer, OUT surcharge integer, OUT total integer) RETURNS record
    LANGUAGE plpgsql IMMUTABLE
    AS $$
begin
  if p_pax < 1 or p_pax > 4 then raise exception 'passengers must be 1 to 4'; end if;
  if p_type = 'special' then
    if p_pax > 3 then raise exception 'special trips allow 1 to 3 passengers'; end if;
    base := 80;
  else
    base := p_pax * case when p_discount = 'student_senior' then 12 else 15 end;
  end if;
  surcharge := case when p_heavy then 9 else 0 end;
  total := base + surcharge;
end $$;


--
-- Name: day_key(timestamp with time zone); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.day_key(ts timestamp with time zone) RETURNS date
    LANGUAGE sql IMMUTABLE
    AS $$
  select ((ts at time zone 'Asia/Manila') - interval '4 hours')::date
$$;


--
-- Name: expire_requests(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.expire_requests() RETURNS void
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
begin
  update rides set rebroadcast_count = 1, expires_at = now() + interval '15 seconds'
  where status = 'requested' and expires_at <= now() and rebroadcast_count = 0;
  update rides set status = 'no_rider'
  where status = 'requested' and expires_at <= now() and rebroadcast_count = 1;
end $$;


--
-- Name: go_off_duty(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.go_off_duty() RETURNS void
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
declare uid uuid := auth.uid();
begin
  if exists (select 1 from rides where rider_id = uid and status in ('accepted','arrived','picked_up')) then
    raise exception 'finish or cancel your active trip first';
  end if;
  update riders set on_duty = false where id = uid;
  update duty_sessions set ended_at = now() where rider_id = uid and ended_at is null;
end $$;


--
-- Name: go_on_duty(double precision, double precision); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.go_on_duty(p_lat double precision, p_lng double precision) RETURNS void
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
declare uid uuid := auth.uid();
begin
  if not exists (select 1 from riders where id = uid and verified) then
    raise exception 'rider not verified';
  end if;
  update riders set on_duty = true, on_duty_since = now(),
    last_position = st_setsrid(st_makepoint(p_lng,p_lat),4326)::geography,
    last_lat = p_lat, last_lng = p_lng, last_position_at = now()
  where id = uid;
  insert into duty_sessions (rider_id) values (uid);
end $$;


--
-- Name: handle_new_user(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.handle_new_user() RETURNS trigger
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
declare v_role user_role :=
  case when new.raw_user_meta_data->>'role' = 'rider' then 'rider' else 'passenger' end::user_role;
begin
  insert into profiles (id, full_name, role)
  values (new.id, coalesce(new.raw_user_meta_data->>'full_name','User'), v_role);
  if v_role = 'rider' then insert into riders (id) values (new.id); end if;
  return new;
end $$;


--
-- Name: inside_gch(public.geography); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.inside_gch(p public.geography) RETURNS boolean
    LANGUAGE sql STABLE SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
  select exists (select 1 from geofence where id = 'gch_polygon_v1' and st_covers(area, p))
$$;


--
-- Name: is_admin(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.is_admin() RETURNS boolean
    LANGUAGE sql STABLE
    AS $$
  select coalesce(auth.jwt() -> 'app_metadata' ->> 'role', '') = 'admin'
$$;


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: rides; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.rides (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    passenger_id uuid NOT NULL,
    rider_id uuid,
    passengers integer NOT NULL,
    trip_type public.trip_type DEFAULT 'regular'::public.trip_type NOT NULL,
    heavy_load boolean DEFAULT false NOT NULL,
    pickup public.geography(Point,4326) NOT NULL,
    dropoff public.geography(Point,4326) NOT NULL,
    pickup_lat double precision NOT NULL,
    pickup_lng double precision NOT NULL,
    drop_lat double precision NOT NULL,
    drop_lng double precision NOT NULL,
    status public.ride_status DEFAULT 'requested'::public.ride_status NOT NULL,
    fare_base integer NOT NULL,
    surcharge integer DEFAULT 0 NOT NULL,
    platform_fee integer DEFAULT 0 NOT NULL,
    total integer NOT NULL,
    rebroadcast_count integer DEFAULT 0 NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    day_key date NOT NULL,
    requested_at timestamp with time zone DEFAULT now() NOT NULL,
    accepted_at timestamp with time zone,
    arrived_at timestamp with time zone,
    picked_up_at timestamp with time zone,
    completed_at timestamp with time zone,
    CONSTRAINT rides_passengers_check CHECK (((passengers >= 1) AND (passengers <= 4)))
);
ALTER TABLE ONLY public.rides ALTER COLUMN id SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN passenger_id SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN rider_id SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN passengers SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN trip_type SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN heavy_load SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN pickup SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN dropoff SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN pickup_lat SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN pickup_lng SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN drop_lat SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN drop_lng SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN status SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN fare_base SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN surcharge SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN platform_fee SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN total SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN rebroadcast_count SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN expires_at SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN day_key SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN requested_at SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN accepted_at SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN arrived_at SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN picked_up_at SET (pg_attver=129010736);
ALTER TABLE ONLY public.rides ALTER COLUMN completed_at SET (pg_attver=129010736);


--
-- Name: pending_requests_near_me(integer); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.pending_requests_near_me(p_radius_m integer DEFAULT 1500) RETURNS SETOF public.rides
    LANGUAGE sql STABLE SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
  select r.* from rides r
  join riders me on me.id = auth.uid() and me.verified and me.on_duty
  where r.status = 'requested'
    and r.expires_at > now()
    and me.last_position is not null
    and st_dwithin(r.pickup, me.last_position, p_radius_m)
    and not exists (select 1 from rides a where a.rider_id = me.id
                    and a.status in ('accepted','arrived','picked_up'))
  order by r.requested_at
$$;


--
-- Name: request_ride(double precision, double precision, double precision, double precision, integer, public.trip_type, boolean); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.request_ride(p_pickup_lng double precision, p_pickup_lat double precision, p_drop_lng double precision, p_drop_lat double precision, p_passengers integer, p_trip public.trip_type, p_heavy boolean) RETURNS uuid
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
declare
  uid uuid := auth.uid();
  v_prof profiles;
  v_pickup geography := st_setsrid(st_makepoint(p_pickup_lng,p_pickup_lat),4326)::geography;
  v_drop   geography := st_setsrid(st_makepoint(p_drop_lng,p_drop_lat),4326)::geography;
  f record;
  v_id uuid;
begin
  select * into v_prof from profiles where id = uid;
  if v_prof.role <> 'passenger' then raise exception 'passengers only'; end if;
  if not inside_gch(v_pickup) then raise exception 'pickup is outside GCH'; end if;
  if not inside_gch(v_drop)   then raise exception 'drop-off is outside GCH'; end if;

  select * into f from calc_fare(p_passengers, p_trip, p_heavy, v_prof.discount);

  insert into rides (passenger_id, passengers, trip_type, heavy_load, pickup, dropoff,
                     pickup_lat, pickup_lng, drop_lat, drop_lng,
                     fare_base, surcharge, platform_fee, total, expires_at, day_key)
  values (uid, p_passengers, p_trip, p_heavy, v_pickup, v_drop,
          p_pickup_lat, p_pickup_lng, p_drop_lat, p_drop_lng,
          f.base, f.surcharge, 2, f.total, now() + interval '15 seconds', day_key(now()))
  returning id into v_id;
  return v_id;
exception when unique_violation then
  raise exception 'you already have an active ride';
end $$;


--
-- Name: rider_submit_details(text, text); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.rider_submit_details(p_plate text, p_photo text) RETURNS void
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
begin
  update riders set plate = p_plate, photo_path = p_photo
  where id = auth.uid() and not verified;
end $$;


--
-- Name: transition_ride(uuid, public.ride_status); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.transition_ride(p_ride uuid, p_to public.ride_status) RETURNS void
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
declare r rides; uid uuid := auth.uid(); v_rider boolean; v_pax boolean;
begin
  select * into r from rides where id = p_ride for update;
  if not found then raise exception 'ride not found'; end if;
  v_rider := r.rider_id = uid;
  v_pax   := r.passenger_id = uid;
  if not (v_rider or v_pax) then raise exception 'not part of this ride'; end if;

  if not (
    (r.status = 'accepted'  and p_to = 'arrived') or
    (r.status = 'arrived'   and p_to = 'picked_up') or
    (r.status = 'picked_up' and p_to = 'completed') or
    (r.status = 'arrived'   and p_to = 'no_show') or
    (r.status in ('requested','accepted','arrived') and p_to = 'cancelled')
  ) then
    raise exception 'invalid transition % to %', r.status, p_to;
  end if;

  if p_to in ('arrived','picked_up','completed','no_show') and not v_rider then
    raise exception 'only the assigned rider can do this';
  end if;
  if p_to = 'cancelled' and r.status = 'requested' and not v_pax then
    raise exception 'only the passenger can cancel a pending request';
  end if;
  if p_to = 'no_show' and now() < r.arrived_at + interval '120 seconds' then
    raise exception 'wait 2 minutes after arriving before marking no-show';
  end if;

  update rides set
    status = p_to,
    arrived_at   = case when p_to = 'arrived'   then now() else arrived_at end,
    picked_up_at = case when p_to = 'picked_up' then now() else picked_up_at end,
    completed_at = case when p_to = 'completed' then now() else completed_at end,
    day_key      = case when p_to = 'completed' then day_key(now()) else day_key end,
    fare_base    = case when p_to in ('no_show','cancelled') then 0 else fare_base end,
    surcharge    = case when p_to in ('no_show','cancelled') then 0 else surcharge end,
    platform_fee = case when p_to in ('no_show','cancelled') then 0 else platform_fee end,
    total        = case when p_to in ('no_show','cancelled') then 0 else total end
  where id = p_ride;
end $$;


--
-- Name: update_rider_position(double precision, double precision); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.update_rider_position(p_lat double precision, p_lng double precision) RETURNS void
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public'
    AS $$
begin
  update riders set
    last_position = st_setsrid(st_makepoint(p_lng,p_lat),4326)::geography,
    last_lat = p_lat, last_lng = p_lng, last_position_at = now()
  where id = auth.uid() and on_duty;
end $$;


--
-- Name: duty_sessions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.duty_sessions (
    id bigint NOT NULL,
    rider_id uuid NOT NULL,
    started_at timestamp with time zone DEFAULT now() NOT NULL,
    ended_at timestamp with time zone
);
ALTER TABLE ONLY public.duty_sessions ALTER COLUMN id SET (pg_attver=129080304);
ALTER TABLE ONLY public.duty_sessions ALTER COLUMN rider_id SET (pg_attver=129080304);
ALTER TABLE ONLY public.duty_sessions ALTER COLUMN started_at SET (pg_attver=129080304);
ALTER TABLE ONLY public.duty_sessions ALTER COLUMN ended_at SET (pg_attver=129080304);


--
-- Name: duty_sessions_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.duty_sessions ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.duty_sessions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: geofence; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.geofence (
    id text NOT NULL,
    area public.geography(Polygon,4326) NOT NULL
);
ALTER TABLE ONLY public.geofence ALTER COLUMN id SET (pg_attver=128993248);
ALTER TABLE ONLY public.geofence ALTER COLUMN area SET (pg_attver=128993248);


--
-- Name: profiles; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.profiles (
    id uuid NOT NULL,
    role public.user_role DEFAULT 'passenger'::public.user_role NOT NULL,
    full_name text NOT NULL,
    phone text,
    discount public.discount_type DEFAULT 'none'::public.discount_type NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);
ALTER TABLE ONLY public.profiles ALTER COLUMN id SET (pg_attver=128900976);
ALTER TABLE ONLY public.profiles ALTER COLUMN role SET (pg_attver=128900976);
ALTER TABLE ONLY public.profiles ALTER COLUMN full_name SET (pg_attver=128900976);
ALTER TABLE ONLY public.profiles ALTER COLUMN phone SET (pg_attver=128900976);
ALTER TABLE ONLY public.profiles ALTER COLUMN discount SET (pg_attver=128900976);
ALTER TABLE ONLY public.profiles ALTER COLUMN created_at SET (pg_attver=128900976);


--
-- Name: riders; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.riders (
    id uuid NOT NULL,
    plate text DEFAULT 'PENDING'::text NOT NULL,
    body_no text,
    photo_path text,
    verified boolean DEFAULT false NOT NULL,
    on_duty boolean DEFAULT false NOT NULL,
    on_duty_since timestamp with time zone,
    last_position public.geography(Point,4326),
    last_lat double precision,
    last_lng double precision,
    last_position_at timestamp with time zone
);
ALTER TABLE ONLY public.riders ALTER COLUMN id SET (pg_attver=128932264);
ALTER TABLE ONLY public.riders ALTER COLUMN plate SET (pg_attver=128932264);
ALTER TABLE ONLY public.riders ALTER COLUMN body_no SET (pg_attver=128932264);
ALTER TABLE ONLY public.riders ALTER COLUMN photo_path SET (pg_attver=128932264);
ALTER TABLE ONLY public.riders ALTER COLUMN verified SET (pg_attver=128932264);
ALTER TABLE ONLY public.riders ALTER COLUMN on_duty SET (pg_attver=128932264);
ALTER TABLE ONLY public.riders ALTER COLUMN on_duty_since SET (pg_attver=128932264);
ALTER TABLE ONLY public.riders ALTER COLUMN last_position SET (pg_attver=128932264);
ALTER TABLE ONLY public.riders ALTER COLUMN last_lat SET (pg_attver=128932264);
ALTER TABLE ONLY public.riders ALTER COLUMN last_lng SET (pg_attver=128932264);
ALTER TABLE ONLY public.riders ALTER COLUMN last_position_at SET (pg_attver=128932264);


--
-- Name: public_rider_cards; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.public_rider_cards AS
 SELECT id,
    plate,
    body_no,
    photo_path,
    last_lat,
    last_lng,
    last_position_at
   FROM public.riders
  WHERE (verified AND on_duty);


--
-- Name: rider_daily_earnings; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.rider_daily_earnings WITH (security_invoker='true') AS
 SELECT rider_id,
    day_key,
    count(*) AS trips,
    sum(passengers) AS passengers,
    sum(fare_base) AS fares,
    sum(surcharge) AS surcharges,
    sum(platform_fee) AS platform_fees,
    sum(total) AS gross,
    sum((total - platform_fee)) AS net,
    count(*) FILTER (WHERE heavy_load) AS heavy_trips
   FROM public.rides
  WHERE (status = 'completed'::public.ride_status)
  GROUP BY rider_id, day_key;


--
-- Name: rider_daily_online; Type: VIEW; Schema: public; Owner: -
--

CREATE VIEW public.rider_daily_online WITH (security_invoker='true') AS
 SELECT rider_id,
    public.day_key(started_at) AS day_key,
    (sum(EXTRACT(epoch FROM (COALESCE(ended_at, now()) - started_at))))::integer AS online_seconds
   FROM public.duty_sessions
  GROUP BY rider_id, (public.day_key(started_at));


--
-- Name: rider_private; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.rider_private (
    rider_id uuid NOT NULL,
    license_no text NOT NULL
);
ALTER TABLE ONLY public.rider_private ALTER COLUMN rider_id SET (pg_attver=128966960);
ALTER TABLE ONLY public.rider_private ALTER COLUMN license_no SET (pg_attver=128966960);


--
-- Name: weather_cache; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.weather_cache (
    id text DEFAULT 'batangas'::text NOT NULL,
    payload jsonb NOT NULL,
    fetched_at timestamp with time zone DEFAULT now() NOT NULL
);
ALTER TABLE ONLY public.weather_cache ALTER COLUMN id SET (pg_attver=129097800);
ALTER TABLE ONLY public.weather_cache ALTER COLUMN payload SET (pg_attver=129097800);
ALTER TABLE ONLY public.weather_cache ALTER COLUMN fetched_at SET (pg_attver=129097800);


--
-- Name: duty_sessions duty_sessions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.duty_sessions
    ADD CONSTRAINT duty_sessions_pkey PRIMARY KEY (id);


--
-- Name: geofence geofence_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.geofence
    ADD CONSTRAINT geofence_pkey PRIMARY KEY (id);


--
-- Name: profiles profiles_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.profiles
    ADD CONSTRAINT profiles_pkey PRIMARY KEY (id);


--
-- Name: rider_private rider_private_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.rider_private
    ADD CONSTRAINT rider_private_pkey PRIMARY KEY (rider_id);


--
-- Name: riders riders_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.riders
    ADD CONSTRAINT riders_pkey PRIMARY KEY (id);


--
-- Name: rides rides_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.rides
    ADD CONSTRAINT rides_pkey PRIMARY KEY (id);


--
-- Name: weather_cache weather_cache_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.weather_cache
    ADD CONSTRAINT weather_cache_pkey PRIMARY KEY (id);


--
-- Name: one_active_per_passenger; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX one_active_per_passenger ON public.rides USING btree (passenger_id) WHERE (status = ANY (ARRAY['requested'::public.ride_status, 'accepted'::public.ride_status, 'arrived'::public.ride_status, 'picked_up'::public.ride_status]));


--
-- Name: one_active_per_rider; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX one_active_per_rider ON public.rides USING btree (rider_id) WHERE (status = ANY (ARRAY['accepted'::public.ride_status, 'arrived'::public.ride_status, 'picked_up'::public.ride_status]));


--
-- Name: rides_pending; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX rides_pending ON public.rides USING btree (status, expires_at) WHERE (status = 'requested'::public.ride_status);


--
-- Name: duty_sessions duty_sessions_rider_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.duty_sessions
    ADD CONSTRAINT duty_sessions_rider_id_fkey FOREIGN KEY (rider_id) REFERENCES public.riders(id);


--
-- Name: profiles profiles_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.profiles
    ADD CONSTRAINT profiles_id_fkey FOREIGN KEY (id) REFERENCES auth.users(id) ON DELETE CASCADE;


--
-- Name: rider_private rider_private_rider_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.rider_private
    ADD CONSTRAINT rider_private_rider_id_fkey FOREIGN KEY (rider_id) REFERENCES public.riders(id) ON DELETE CASCADE;


--
-- Name: riders riders_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.riders
    ADD CONSTRAINT riders_id_fkey FOREIGN KEY (id) REFERENCES public.profiles(id) ON DELETE CASCADE;


--
-- Name: rides rides_passenger_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.rides
    ADD CONSTRAINT rides_passenger_id_fkey FOREIGN KEY (passenger_id) REFERENCES public.profiles(id);


--
-- Name: rides rides_rider_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.rides
    ADD CONSTRAINT rides_rider_id_fkey FOREIGN KEY (rider_id) REFERENCES public.riders(id);


--
-- Name: duty_sessions duty_read; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY duty_read ON public.duty_sessions FOR SELECT USING ((rider_id = auth.uid()));


--
-- Name: duty_sessions; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.duty_sessions ENABLE ROW LEVEL SECURITY;

--
-- Name: geofence; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.geofence ENABLE ROW LEVEL SECURITY;

--
-- Name: geofence geofence_read; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY geofence_read ON public.geofence FOR SELECT USING (true);


--
-- Name: rider_private license_admin; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY license_admin ON public.rider_private USING (public.is_admin()) WITH CHECK (public.is_admin());


--
-- Name: profiles; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;

--
-- Name: profiles profiles_read; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY profiles_read ON public.profiles FOR SELECT USING (((id = auth.uid()) OR public.is_admin()));


--
-- Name: profiles profiles_update; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY profiles_update ON public.profiles FOR UPDATE USING ((id = auth.uid())) WITH CHECK ((id = auth.uid()));


--
-- Name: rider_private; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.rider_private ENABLE ROW LEVEL SECURITY;

--
-- Name: riders; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.riders ENABLE ROW LEVEL SECURITY;

--
-- Name: riders riders_read; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY riders_read ON public.riders FOR SELECT USING (((id = auth.uid()) OR public.is_admin()));


--
-- Name: rides; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.rides ENABLE ROW LEVEL SECURITY;

--
-- Name: rides rides_read; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY rides_read ON public.rides FOR SELECT USING (((passenger_id = auth.uid()) OR (rider_id = auth.uid()) OR public.is_admin()));


--
-- Name: rides rides_rider_pending_read; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY rides_rider_pending_read ON public.rides FOR SELECT TO authenticated USING (((status = 'requested'::public.ride_status) AND (expires_at > now()) AND (EXISTS ( SELECT 1
   FROM public.riders r
  WHERE ((r.id = auth.uid()) AND r.on_duty AND r.verified)))));


--
-- Name: weather_cache; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.weather_cache ENABLE ROW LEVEL SECURITY;

--
-- Name: weather_cache weather_read; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY weather_read ON public.weather_cache FOR SELECT USING (true);


--
-- PostgreSQL database dump complete
--

\unrestrict vmkplFyWQLCu908CDrd2diK7w7ekpfvnbbyHDjVHa7Vs1knJr6gzrO2EcQNodTd


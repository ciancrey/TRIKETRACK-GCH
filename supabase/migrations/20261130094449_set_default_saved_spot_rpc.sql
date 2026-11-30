create or replace function public.set_default_saved_spot(p_spot_id uuid)
returns void
language plpgsql
security invoker
set search_path = ''
as $$
declare
    v_user_id uuid := (select auth.uid());
begin
    if v_user_id is null then
        raise exception 'Authentication is required';
    end if;

    perform pg_catalog.pg_advisory_xact_lock(
        pg_catalog.hashtextextended(v_user_id::text, 0)
    );

    update public.saved_spots
    set is_default = false
    where user_id = v_user_id
      and is_default;

    update public.saved_spots
    set is_default = true
    where id = p_spot_id
      and user_id = v_user_id;

    if not found then
        raise exception 'Saved spot not found';
    end if;
end;
$$;

revoke all on function public.set_default_saved_spot(uuid) from public, anon, authenticated;
grant execute on function public.set_default_saved_spot(uuid) to authenticated;
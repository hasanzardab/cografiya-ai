-- Profil sinxronizasiyası (sayt + tətbiq). Supabase → SQL Editor-da bir dəfə işə salın.
create table if not exists public.app_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  data jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now()
);
-- Birbaşa giriş bağlıdır: yalnız aşağıdakı funksiyalar, hər kəs öz profilinə.
alter table public.app_profiles enable row level security;

create or replace function public.profile_get() returns jsonb
language sql security definer set search_path = '' as $$
  select coalesce((select data from public.app_profiles where user_id = auth.uid()), '{}'::jsonb);
$$;

create or replace function public.profile_set(p_data jsonb) returns void
language plpgsql security definer set search_path = '' as $$
begin
  if auth.uid() is null then raise exception 'AUTH'; end if;
  if jsonb_typeof(p_data) <> 'object' or length(p_data::text) > 400000 then raise exception 'DATA'; end if;
  insert into public.app_profiles (user_id, data) values (auth.uid(), p_data)
  on conflict (user_id) do update set data = excluded.data, updated_at = now();
end $$;

revoke execute on function public.profile_get(), public.profile_set(jsonb) from public, anon;
grant execute on function public.profile_get(), public.profile_set(jsonb) to authenticated;

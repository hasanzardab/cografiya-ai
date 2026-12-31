-- Test nəticələri və səhv dəftərinin sinxronizasiyası.
-- Supabase → SQL Editor → New query → hamısını yapışdırıb "Run". Təkrar işə salmaq təhlükəsizdir.
create table if not exists public.app_progress (
  user_id uuid primary key references auth.users(id) on delete cascade,
  data jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now()
);
alter table public.app_progress enable row level security;

-- Hər istifadəçi yalnız öz sətrini görür və dəyişir.
drop policy if exists app_progress_own on public.app_progress;
create policy app_progress_own on public.app_progress for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));
revoke all on public.app_progress from anon;
grant select, insert, update on public.app_progress to authenticated;

create or replace function public.progress_get() returns jsonb
language sql security invoker set search_path = '' as $$
  select coalesce((select data from public.app_progress where user_id = auth.uid()), '{}'::jsonb);
$$;

create or replace function public.progress_set(p_data jsonb) returns void
language plpgsql security invoker set search_path = '' as $$
begin
  if auth.uid() is null then raise exception 'AUTH'; end if;
  if jsonb_typeof(p_data) <> 'object' or length(p_data::text) > 2000000 then raise exception 'DATA'; end if;
  insert into public.app_progress (user_id, data) values (auth.uid(), p_data)
  on conflict (user_id) do update set data = excluded.data, updated_at = now();
end $$;

revoke execute on function public.progress_get(), public.progress_set(jsonb) from public, anon;
grant execute on function public.progress_get(), public.progress_set(jsonb) to authenticated;

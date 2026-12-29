-- Supabase → SQL Editor. E-poçtu öz admin hesabınızla əvəz edin.
create table if not exists public.app_admins (user_id uuid primary key references auth.users(id) on delete cascade);
alter table public.app_admins enable row level security;

create or replace function public.is_app_admin() returns boolean
language sql security definer set search_path = '' stable
as $$ select exists (select 1 from public.app_admins where user_id = auth.uid()) $$;

grant select on public.feedback to authenticated;
drop policy if exists "feedback admin read" on public.feedback;
create policy "feedback admin read" on public.feedback for select to authenticated using (public.is_app_admin());

drop policy if exists "feedback shots admin read" on storage.objects;
create policy "feedback shots admin read" on storage.objects for select to authenticated
  using (bucket_id = 'feedback-shots' and public.is_app_admin());

insert into public.app_admins (user_id)
select id from auth.users where email = 'hasan.zardab@gmail.com'
on conflict do nothing;

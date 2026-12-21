-- Tətbiqin «Bildir» bölməsi. Supabase → SQL Editor-da bir dəfə işə salın.
-- Hər kəs yaza bilər, amma heç kim (tətbiq/sayt açarı ilə) oxuya bilməz. Mesajlara Table Editor-dan baxın.
create table if not exists public.feedback (
  id bigint generated always as identity primary key,
  created_at timestamptz not null default now(),
  kind text not null check (char_length(kind) <= 20),
  message text not null check (char_length(message) between 3 and 2000),
  contact text check (char_length(contact) <= 120),
  app_version text check (char_length(app_version) <= 30)
);
alter table public.feedback enable row level security;
drop policy if exists "feedback insert" on public.feedback;
create policy "feedback insert" on public.feedback for insert to anon, authenticated with check (true);
grant insert on public.feedback to anon, authenticated;

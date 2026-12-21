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

-- Ekran şəkli ilə xəta bildirişi: şəkillər şəxsi (public olmayan) bucket-də saxlanır.
-- Hər kəs yalnız yükləyə bilər; oxumaq/silmək üçün Supabase Dashboard → Storage → feedback-shots.
alter table public.feedback add column if not exists screenshot_path text check (char_length(screenshot_path) <= 120);

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('feedback-shots', 'feedback-shots', false, 2097152, array['image/jpeg'])
on conflict (id) do nothing;

drop policy if exists "feedback shots insert" on storage.objects;
create policy "feedback shots insert" on storage.objects for insert to anon, authenticated
  with check (bucket_id = 'feedback-shots');

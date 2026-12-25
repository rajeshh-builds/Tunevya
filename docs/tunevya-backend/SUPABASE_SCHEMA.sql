-- Tunevya — Supabase Postgres Schema (with strict Row Level Security)
-- Paste into Supabase Dashboard -> SQL Editor -> Run

create table if not exists public.user_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default 'Tunevya Listener',
  username text not null default '@tunevya',
  preferred_languages text[] not null default array['Telugu'],
  total_plays integer not null default 0,
  updated_at timestamptz not null default now()
);

alter table public.user_profiles enable row level security;

create policy "Users can read own profile"
  on public.user_profiles for select
  using (auth.uid() = user_id);

create policy "Users can insert/update own profile"
  on public.user_profiles for insert
  with check (auth.uid() = user_id);

create policy "Users can update own profile"
  on public.user_profiles for update
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

create table if not exists public.user_notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  body text not null,
  action text not null default 'daily_mix',
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);

alter table public.user_notifications enable row level security;

create policy "Users can read own notifications"
  on public.user_notifications for select
  using (auth.uid() = user_id);

create policy "Users can mark own notifications read"
  on public.user_notifications for update
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

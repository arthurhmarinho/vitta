-- Vitta — Fase 0: Schema inicial, triggers, helpers, RPC e RLS

-- ============================================================================
-- 1. Helper genérico de updated_at
-- ============================================================================
create or replace function public.set_updated_at()
returns trigger
language plpgsql
set search_path = public
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

-- ============================================================================
-- 2. Tabelas do domínio núcleo (8 tabelas)
-- ============================================================================

-- 2.1 profiles
create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  role text not null default 'student' check (role in ('coach', 'student')),
  full_name text not null default '',
  handle text unique check (handle is null or handle ~ '^[a-z0-9_]{3,24}$'),
  avatar_url text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create trigger set_profiles_updated_at
  before update on public.profiles
  for each row execute function public.set_updated_at();

-- Impede que o cliente altere o próprio papel via PostgREST/API autenticada
create or replace function public.prevent_role_change()
returns trigger
language plpgsql
set search_path = public
as $$
begin
  if auth.uid() is not null and new.role is distinct from old.role then
    raise exception 'Não é permitido alterar o papel do usuário.';
  end if;
  return new;
end;
$$;

create trigger prevent_profiles_role_change
  before update on public.profiles
  for each row execute function public.prevent_role_change();

-- 2.2 coach_students
create table public.coach_students (
  id uuid primary key default gen_random_uuid(),
  coach_id uuid not null references public.profiles(id) on delete cascade,
  student_id uuid not null references public.profiles(id) on delete cascade,
  status text not null default 'active' check (status in ('active', 'archived')),
  weekly_goal smallint not null default 4 check (weekly_goal between 1 and 7),
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (coach_id, student_id),
  check (coach_id <> student_id)
);

create trigger set_coach_students_updated_at
  before update on public.coach_students
  for each row execute function public.set_updated_at();

-- 2.3 coach_invites
create table public.coach_invites (
  id uuid primary key default gen_random_uuid(),
  coach_id uuid not null references public.profiles(id) on delete cascade,
  code text not null unique check (code ~ '^[A-Z0-9]{6,12}$'),
  expires_at timestamptz not null,
  max_uses integer not null default 1 check (max_uses >= 1),
  uses_count integer not null default 0 check (uses_count >= 0 and uses_count <= max_uses),
  created_at timestamptz not null default now()
);

-- 2.4 exercises
create table public.exercises (
  id uuid primary key default gen_random_uuid(),
  coach_id uuid references public.profiles(id) on delete cascade,
  name text not null check (char_length(trim(name)) between 2 and 120),
  muscle_group text not null check (char_length(trim(muscle_group)) between 2 and 60),
  equipment text,
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create unique index exercises_global_name_unique
  on public.exercises (lower(name))
  where coach_id is null;

create unique index exercises_coach_name_unique
  on public.exercises (coach_id, lower(name))
  where coach_id is not null;

create trigger set_exercises_updated_at
  before update on public.exercises
  for each row execute function public.set_updated_at();

-- 2.5 workouts
create table public.workouts (
  id uuid primary key default gen_random_uuid(),
  coach_id uuid not null references public.profiles(id) on delete cascade,
  student_id uuid references public.profiles(id) on delete cascade,
  title text not null check (char_length(trim(title)) between 1 and 120),
  coach_note text,
  estimated_minutes smallint check (estimated_minutes is null or estimated_minutes between 5 and 300),
  sort_order smallint not null default 0,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create trigger set_workouts_updated_at
  before update on public.workouts
  for each row execute function public.set_updated_at();

-- 2.6 workout_exercises
create table public.workout_exercises (
  id uuid primary key default gen_random_uuid(),
  workout_id uuid not null references public.workouts(id) on delete cascade,
  exercise_id uuid not null references public.exercises(id) on delete restrict,
  sort_order smallint not null default 0,
  target_sets smallint not null check (target_sets between 1 and 30),
  target_reps smallint not null check (target_reps between 1 and 100),
  target_load_kg numeric(6,2) check (target_load_kg is null or target_load_kg >= 0),
  target_rpe smallint check (target_rpe is null or target_rpe between 1 and 10),
  rest_seconds smallint check (rest_seconds is null or rest_seconds between 0 and 600),
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create trigger set_workout_exercises_updated_at
  before update on public.workout_exercises
  for each row execute function public.set_updated_at();

-- 2.7 workout_sessions
create table public.workout_sessions (
  id uuid primary key default gen_random_uuid(),
  student_id uuid not null references public.profiles(id) on delete cascade,
  workout_id uuid references public.workouts(id) on delete set null,
  title text not null check (char_length(trim(title)) between 1 and 120),
  started_at timestamptz not null default now(),
  completed_at timestamptz check (completed_at is null or completed_at >= started_at),
  notes text,
  pain_flag boolean not null default false,
  pain_note text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create trigger set_workout_sessions_updated_at
  before update on public.workout_sessions
  for each row execute function public.set_updated_at();

-- 2.8 session_sets
create table public.session_sets (
  id uuid primary key default gen_random_uuid(),
  session_id uuid not null references public.workout_sessions(id) on delete cascade,
  exercise_id uuid not null references public.exercises(id) on delete restrict,
  set_number smallint not null check (set_number >= 1),
  load_kg numeric(6,2) not null check (load_kg >= 0),
  reps smallint not null check (reps >= 0),
  rpe smallint check (rpe is null or rpe between 1 and 10),
  notes text,
  performed_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create trigger set_session_sets_updated_at
  before update on public.session_sets
  for each row execute function public.set_updated_at();

-- ============================================================================
-- 3. Índices essenciais
-- ============================================================================
create index coach_students_coach_status_idx on public.coach_students (coach_id, status);
create index coach_students_student_status_idx on public.coach_students (student_id, status);
create index workouts_student_active_idx on public.workouts (student_id, is_active);
create index workouts_coach_idx on public.workouts (coach_id);
create index workout_exercises_workout_order_idx on public.workout_exercises (workout_id, sort_order);
create index workout_sessions_student_started_idx on public.workout_sessions (student_id, started_at desc);
create index session_sets_session_exercise_set_idx on public.session_sets (session_id, exercise_id, set_number);
create index session_sets_exercise_performed_idx on public.session_sets (exercise_id, performed_at desc);

-- ============================================================================
-- 4. Triggers e funções de segurança (SECURITY DEFINER, search_path = public)
-- ============================================================================
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  v_role text;
  v_full_name text;
begin
  v_role := case
    when new.raw_user_meta_data->>'role' in ('coach', 'student')
      then new.raw_user_meta_data->>'role'
    else 'student'
  end;
  v_full_name := coalesce(trim(new.raw_user_meta_data->>'full_name'), '');

  insert into public.profiles (id, role, full_name)
  values (new.id, v_role, v_full_name)
  on conflict (id) do nothing;

  return new;
end;
$$;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

create or replace function public.is_coach()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.profiles
    where id = (select auth.uid())
      and role = 'coach'
  );
$$;

create or replace function public.is_coach_of(p_student_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.coach_students
    where coach_id = (select auth.uid())
      and student_id = p_student_id
      and status = 'active'
  );
$$;

create or replace function public.redeem_coach_invite(p_code text)
returns public.coach_students
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := (select auth.uid());
  v_code text := upper(trim(coalesce(p_code, '')));
  v_invite public.coach_invites;
  v_existing public.coach_students;
  v_link public.coach_students;
begin
  if v_uid is null then
    raise exception 'Autenticação necessária para resgatar convite.';
  end if;

  if v_code = '' then
    raise exception 'Código de convite inválido.';
  end if;

  select *
    into v_invite
    from public.coach_invites
   where code = v_code
   for update;

  if not found then
    raise exception 'Convite não encontrado.';
  end if;

  if v_invite.expires_at <= now() then
    raise exception 'Convite expirado.';
  end if;

  if v_invite.uses_count >= v_invite.max_uses then
    raise exception 'Convite esgotado.';
  end if;

  if v_invite.coach_id = v_uid then
    raise exception 'Você não pode resgatar seu próprio convite.';
  end if;

  select *
    into v_existing
    from public.coach_students
   where coach_id = v_invite.coach_id
     and student_id = v_uid
   for update;

  if found and v_existing.status = 'active' then
    raise exception 'Vínculo já ativo com este coach.';
  end if;

  insert into public.coach_students (coach_id, student_id, status)
  values (v_invite.coach_id, v_uid, 'active')
  on conflict (coach_id, student_id)
  do update set status = 'active', updated_at = now()
  returning * into v_link;

  update public.coach_invites
     set uses_count = uses_count + 1
   where id = v_invite.id;

  return v_link;
end;
$$;

revoke all on function public.redeem_coach_invite(text) from public;
grant execute on function public.redeem_coach_invite(text) to authenticated;

-- ============================================================================
-- 5. Row Level Security (habilitada em TODAS as 8 tabelas)
-- ============================================================================
alter table public.profiles enable row level security;
alter table public.coach_students enable row level security;
alter table public.coach_invites enable row level security;
alter table public.exercises enable row level security;
alter table public.workouts enable row level security;
alter table public.workout_exercises enable row level security;
alter table public.workout_sessions enable row level security;
alter table public.session_sets enable row level security;

-- 5.1 profiles
create policy profiles_select_visible
  on public.profiles
  for select
  to authenticated
  using (
    id = (select auth.uid())
    or public.is_coach_of(id)
    or exists (
      select 1
      from public.coach_students cs
      where cs.coach_id = profiles.id
        and cs.student_id = (select auth.uid())
        and cs.status = 'active'
    )
  );

create policy profiles_update_own
  on public.profiles
  for update
  to authenticated
  using (id = (select auth.uid()))
  with check (id = (select auth.uid()));

-- 5.2 coach_students
create policy coach_students_select_participants
  on public.coach_students
  for select
  to authenticated
  using (
    coach_id = (select auth.uid())
    or student_id = (select auth.uid())
  );

create policy coach_students_insert_coach
  on public.coach_students
  for insert
  to authenticated
  with check (
    coach_id = (select auth.uid())
    and public.is_coach()
  );

create policy coach_students_update_coach
  on public.coach_students
  for update
  to authenticated
  using (
    coach_id = (select auth.uid())
    and public.is_coach()
  )
  with check (
    coach_id = (select auth.uid())
    and public.is_coach()
  );

create policy coach_students_delete_coach
  on public.coach_students
  for delete
  to authenticated
  using (
    coach_id = (select auth.uid())
    and public.is_coach()
  );

-- 5.3 coach_invites
create policy coach_invites_select_owner
  on public.coach_invites
  for select
  to authenticated
  using (
    coach_id = (select auth.uid())
    and public.is_coach()
  );

create policy coach_invites_insert_owner
  on public.coach_invites
  for insert
  to authenticated
  with check (
    coach_id = (select auth.uid())
    and public.is_coach()
  );

create policy coach_invites_delete_owner
  on public.coach_invites
  for delete
  to authenticated
  using (
    coach_id = (select auth.uid())
    and public.is_coach()
  );

-- 5.4 exercises
create policy exercises_select_visible
  on public.exercises
  for select
  to authenticated
  using (
    coach_id is null
    or coach_id = (select auth.uid())
    or exists (
      select 1
      from public.coach_students cs
      where cs.coach_id = exercises.coach_id
        and cs.student_id = (select auth.uid())
        and cs.status = 'active'
    )
  );

create policy exercises_insert_coach
  on public.exercises
  for insert
  to authenticated
  with check (
    coach_id = (select auth.uid())
    and public.is_coach()
  );

create policy exercises_update_coach
  on public.exercises
  for update
  to authenticated
  using (
    coach_id = (select auth.uid())
    and public.is_coach()
  )
  with check (
    coach_id = (select auth.uid())
    and public.is_coach()
  );

create policy exercises_delete_coach
  on public.exercises
  for delete
  to authenticated
  using (
    coach_id = (select auth.uid())
    and public.is_coach()
  );

-- 5.5 workouts
create policy workouts_select_visible
  on public.workouts
  for select
  to authenticated
  using (
    coach_id = (select auth.uid())
    or (student_id = (select auth.uid()) and is_active = true)
  );

create policy workouts_insert_coach
  on public.workouts
  for insert
  to authenticated
  with check (
    coach_id = (select auth.uid())
    and public.is_coach()
    and (student_id is null or public.is_coach_of(student_id))
  );

create policy workouts_update_coach
  on public.workouts
  for update
  to authenticated
  using (
    coach_id = (select auth.uid())
    and public.is_coach()
  )
  with check (
    coach_id = (select auth.uid())
    and public.is_coach()
    and (student_id is null or public.is_coach_of(student_id))
  );

create policy workouts_delete_coach
  on public.workouts
  for delete
  to authenticated
  using (
    coach_id = (select auth.uid())
    and public.is_coach()
  );

-- 5.6 workout_exercises
create policy workout_exercises_select_visible
  on public.workout_exercises
  for select
  to authenticated
  using (
    exists (
      select 1
      from public.workouts w
      where w.id = workout_exercises.workout_id
        and (
          w.coach_id = (select auth.uid())
          or (w.student_id = (select auth.uid()) and w.is_active = true)
        )
    )
  );

create policy workout_exercises_insert_coach
  on public.workout_exercises
  for insert
  to authenticated
  with check (
    public.is_coach()
    and exists (
      select 1
      from public.workouts w
      where w.id = workout_exercises.workout_id
        and w.coach_id = (select auth.uid())
    )
  );

create policy workout_exercises_update_coach
  on public.workout_exercises
  for update
  to authenticated
  using (
    public.is_coach()
    and exists (
      select 1
      from public.workouts w
      where w.id = workout_exercises.workout_id
        and w.coach_id = (select auth.uid())
    )
  )
  with check (
    public.is_coach()
    and exists (
      select 1
      from public.workouts w
      where w.id = workout_exercises.workout_id
        and w.coach_id = (select auth.uid())
    )
  );

create policy workout_exercises_delete_coach
  on public.workout_exercises
  for delete
  to authenticated
  using (
    public.is_coach()
    and exists (
      select 1
      from public.workouts w
      where w.id = workout_exercises.workout_id
        and w.coach_id = (select auth.uid())
    )
  );

-- 5.7 workout_sessions
create policy workout_sessions_select_visible
  on public.workout_sessions
  for select
  to authenticated
  using (
    student_id = (select auth.uid())
    or public.is_coach_of(student_id)
  );

create policy workout_sessions_insert_own
  on public.workout_sessions
  for insert
  to authenticated
  with check (student_id = (select auth.uid()));

create policy workout_sessions_update_own
  on public.workout_sessions
  for update
  to authenticated
  using (student_id = (select auth.uid()))
  with check (student_id = (select auth.uid()));

create policy workout_sessions_delete_own
  on public.workout_sessions
  for delete
  to authenticated
  using (student_id = (select auth.uid()));

-- 5.8 session_sets
create policy session_sets_select_visible
  on public.session_sets
  for select
  to authenticated
  using (
    exists (
      select 1
      from public.workout_sessions ws
      where ws.id = session_sets.session_id
        and (
          ws.student_id = (select auth.uid())
          or public.is_coach_of(ws.student_id)
        )
    )
  );

create policy session_sets_insert_own
  on public.session_sets
  for insert
  to authenticated
  with check (
    exists (
      select 1
      from public.workout_sessions ws
      where ws.id = session_sets.session_id
        and ws.student_id = (select auth.uid())
    )
  );

create policy session_sets_update_own
  on public.session_sets
  for update
  to authenticated
  using (
    exists (
      select 1
      from public.workout_sessions ws
      where ws.id = session_sets.session_id
        and ws.student_id = (select auth.uid())
    )
  )
  with check (
    exists (
      select 1
      from public.workout_sessions ws
      where ws.id = session_sets.session_id
        and ws.student_id = (select auth.uid())
    )
  );

create policy session_sets_delete_own
  on public.session_sets
  for delete
  to authenticated
  using (
    exists (
      select 1
      from public.workout_sessions ws
      where ws.id = session_sets.session_id
        and ws.student_id = (select auth.uid())
    )
  );

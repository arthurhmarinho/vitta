-- Vitta — Fase 7: importação de histórico de treinos (aluno e coach)

-- 1. Marca de importação: import_id permite desfazer o lote; imported_by diz quem importou.
alter table public.workout_sessions
  add column import_id uuid,
  add column imported_by uuid references public.profiles(id) on delete set null,
  add constraint workout_sessions_import_check
    check (imported_by is null or import_id is not null);

create index workout_sessions_import_idx
  on public.workout_sessions (import_id)
  where import_id is not null;

-- 2. exercises.coach_id passa a significar "dono": o aluno pode ter exercícios próprios vindos da importação.
drop policy exercises_insert_coach on public.exercises;
create policy exercises_insert_own
  on public.exercises
  for insert
  to authenticated
  with check (coach_id = (select auth.uid()));

-- O coach precisa ler o nome dos exercícios próprios do aluno no progresso.
create policy exercises_select_student_owned
  on public.exercises
  for select
  to authenticated
  using (public.is_coach_of(coach_id));

-- 3. O coach só grava e só apaga sessões que ele mesmo importou para aluno ativo da turma.
create policy workout_sessions_insert_import
  on public.workout_sessions
  for insert
  to authenticated
  with check (
    imported_by = (select auth.uid())
    and import_id is not null
    and public.is_coach_of(student_id)
  );

create policy workout_sessions_delete_import
  on public.workout_sessions
  for delete
  to authenticated
  using (
    imported_by = (select auth.uid())
    and public.is_coach_of(student_id)
  );

create policy session_sets_insert_import
  on public.session_sets
  for insert
  to authenticated
  with check (
    exists (
      select 1
      from public.workout_sessions ws
      where ws.id = session_sets.session_id
        and ws.imported_by = (select auth.uid())
        and public.is_coach_of(ws.student_id)
    )
  );

-- 4. Gravação atômica. SECURITY INVOKER: as políticas acima continuam valendo.
create or replace function public.import_workout_history(
  p_student_id uuid,
  p_import_id uuid,
  p_exercises jsonb,
  p_sessions jsonb
)
returns integer
language plpgsql
security invoker
set search_path = ''
as $$
declare
  v_ids uuid[];
begin
  insert into public.exercises (id, coach_id, name, muscle_group)
  select e.id, (select auth.uid()), trim(e.name), trim(e.muscle_group)
  from jsonb_to_recordset(p_exercises) as e(id uuid, name text, muscle_group text)
  on conflict (id) do nothing;

  -- A FK ignora RLS; aqui garantimos que o usuário enxerga cada exercício.
  if exists (
    select 1
    from jsonb_to_recordset(p_sessions) as s(sets jsonb)
    cross join lateral jsonb_to_recordset(s.sets) as st(exercise_id uuid)
    where not exists (select 1 from public.exercises ex where ex.id = st.exercise_id)
  ) then
    raise exception 'Exercício inexistente ou sem acesso.' using errcode = '23503';
  end if;

  with inserted as (
    insert into public.workout_sessions
      (id, student_id, workout_id, title, started_at, completed_at, import_id, imported_by)
    select
      s.id,
      p_student_id,
      (select w.id from public.workouts w where w.id = s.workout_id and w.student_id = p_student_id),
      trim(s.title),
      s.started_at,
      s.started_at,
      p_import_id,
      (select auth.uid())
    from jsonb_to_recordset(p_sessions)
      as s(id uuid, workout_id uuid, title text, started_at timestamptz)
    on conflict (id) do nothing
    returning id
  )
  select coalesce(array_agg(id), '{}') into v_ids from inserted;

  -- Só as sessões criadas agora recebem séries: repetir o envio não duplica nada.
  insert into public.session_sets
    (session_id, exercise_id, set_number, load_kg, reps, rpe, notes, performed_at)
  select s.id, st.exercise_id, st.set_number, st.load_kg, st.reps, st.rpe, st.notes, s.started_at
  from jsonb_to_recordset(p_sessions) as s(id uuid, started_at timestamptz, sets jsonb)
  cross join lateral jsonb_to_recordset(s.sets)
    as st(exercise_id uuid, set_number smallint, load_kg numeric, reps smallint, rpe smallint, notes text)
  where s.id = any(v_ids);

  return cardinality(v_ids);
end;
$$;

revoke all on function public.import_workout_history(uuid, uuid, jsonb, jsonb) from public, anon;
grant execute on function public.import_workout_history(uuid, uuid, jsonb, jsonb) to authenticated;

-- 5. Mais exercícios globais, para a importação reconhecer sem criar duplicados.
insert into public.exercises (coach_id, name, muscle_group, equipment)
select null, v.name, v.muscle_group, v.equipment
from (values
  ('Agachamento no Smith', 'Pernas', 'Smith'),
  ('Agachamento búlgaro', 'Pernas', 'Halteres'),
  ('Agachamento sumô', 'Pernas', 'Halteres'),
  ('Agachamento hack', 'Pernas', 'Máquina'),
  ('Leg press 45°', 'Pernas', 'Máquina'),
  ('Cadeira flexora', 'Pernas', 'Máquina'),
  ('Cadeira abdutora', 'Pernas', 'Máquina'),
  ('Cadeira adutora', 'Pernas', 'Máquina'),
  ('Passada', 'Pernas', 'Halteres'),
  ('Panturrilha sentado', 'Pernas', 'Máquina'),
  ('Panturrilha no leg press', 'Pernas', 'Máquina'),
  ('Glúteo na polia', 'Pernas', 'Cabo'),
  ('Supino reto com halteres', 'Peito', 'Halteres'),
  ('Supino inclinado', 'Peito', 'Barra'),
  ('Supino declinado', 'Peito', 'Barra'),
  ('Supino máquina', 'Peito', 'Máquina'),
  ('Crucifixo com halteres', 'Peito', 'Halteres'),
  ('Crossover', 'Peito', 'Cabo'),
  ('Flexão de braço', 'Peito', 'Peso corporal'),
  ('Barra fixa', 'Costas', 'Peso corporal'),
  ('Puxada com triângulo', 'Costas', 'Cabo'),
  ('Pulldown', 'Costas', 'Cabo'),
  ('Remada unilateral', 'Costas', 'Halteres'),
  ('Remada cavalinho', 'Costas', 'Barra'),
  ('Remada máquina', 'Costas', 'Máquina'),
  ('Encolhimento', 'Costas', 'Halteres'),
  ('Desenvolvimento máquina', 'Ombros', 'Máquina'),
  ('Desenvolvimento militar', 'Ombros', 'Barra'),
  ('Elevação lateral na polia', 'Ombros', 'Cabo'),
  ('Elevação frontal', 'Ombros', 'Halteres'),
  ('Crucifixo inverso', 'Ombros', 'Máquina'),
  ('Remada alta', 'Ombros', 'Barra'),
  ('Rosca alternada', 'Braços', 'Halteres'),
  ('Rosca scott', 'Braços', 'Barra'),
  ('Rosca concentrada', 'Braços', 'Halteres'),
  ('Rosca na polia', 'Braços', 'Cabo'),
  ('Tríceps barra', 'Braços', 'Cabo'),
  ('Tríceps francês', 'Braços', 'Halteres'),
  ('Tríceps coice', 'Braços', 'Halteres'),
  ('Mergulho', 'Braços', 'Peso corporal'),
  ('Abdominal supra', 'Core', 'Peso corporal'),
  ('Abdominal máquina', 'Core', 'Máquina'),
  ('Elevação de pernas', 'Core', 'Peso corporal'),
  ('Prancha lateral', 'Core', 'Peso corporal')
) as v(name, muscle_group, equipment)
on conflict (lower(name)) where coach_id is null do nothing;

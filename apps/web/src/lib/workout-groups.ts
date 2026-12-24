import type { HydratedWorkout } from "@/lib/api/workouts";
import { titleKey } from "@/lib/format";

export type StudentOption = {
  id: string;
  full_name: string;
  handle: string | null;
};

export function filterWorkouts(workouts: HydratedWorkout[], query: string): HydratedWorkout[] {
  const needle = titleKey(query);
  if (!needle) return workouts;
  return workouts.filter((w) =>
    [
      w.title,
      w.student?.full_name,
      w.student?.handle ? `@${w.student.handle}` : null,
      ...w.exercises.map((item) => item.exercise?.name),
    ].some((text) => text && titleKey(text).includes(needle))
  );
}

/** A ordem que o aluno vê. */
function compareForStudent(a: HydratedWorkout, b: HydratedWorkout): number {
  return a.sort_order - b.sort_order || a.created_at.localeCompare(b.created_at);
}

export function groupByStudent(workouts: HydratedWorkout[], students: StudentOption[]) {
  const sorted = workouts.filter((w) => w.student_id).sort(compareForStudent);
  const listed = new Set(students.map((s) => s.id));
  const groups = [...students]
    .sort((a, b) => a.full_name.localeCompare(b.full_name, "pt-BR"))
    .map((student) => ({ student, workouts: sorted.filter((w) => w.student_id === student.id) }))
    .filter((group) => group.workouts.length > 0);
  return { groups, archived: sorted.filter((w) => !listed.has(w.student_id!)) };
}

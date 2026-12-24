import { describe, expect, it } from "vitest";
import type { HydratedWorkout } from "@/lib/api/workouts";
import { filterWorkouts, groupByStudent } from "@/lib/workout-groups";

function workout(
  id: string,
  extra: { student?: [string, string, string]; title?: string; exercise?: string; sort?: number; created?: string } = {}
): HydratedWorkout {
  const [studentId, name, handle] = extra.student ?? [null, null, null];
  return {
    id,
    title: extra.title ?? id,
    student_id: studentId,
    student: studentId ? { id: studentId, full_name: name!, handle } : null,
    sort_order: extra.sort ?? 0,
    created_at: extra.created ?? "2026-01-01",
    exercises: extra.exercise ? [{ exercise: { name: extra.exercise } }] : [],
  } as unknown as HydratedWorkout;
}

const ids = (list: HydratedWorkout[]) => list.map((w) => w.id);

describe("filterWorkouts", () => {
  const list = [
    workout("a", { title: "Inferiores Á" }),
    workout("b", { student: ["s1", "Márcia", "mar_cia"] }),
    workout("c", { exercise: "Elevação pélvica" }),
  ];

  it("ignora acento e caixa em título, aluno, @handle e exercício", () => {
    expect(ids(filterWorkouts(list, "inferiores a"))).toEqual(["a"]);
    expect(ids(filterWorkouts(list, "marcia"))).toEqual(["b"]);
    expect(ids(filterWorkouts(list, "@MAR_"))).toEqual(["b"]);
    expect(ids(filterWorkouts(list, "elevacao"))).toEqual(["c"]);
    expect(filterWorkouts(list, "  ")).toEqual(list);
  });
});

describe("groupByStudent", () => {
  const students = [
    { id: "s2", full_name: "Bruno", handle: null },
    { id: "s1", full_name: "Álvaro", handle: null },
    { id: "s3", full_name: "Sem treino", handle: null },
  ];

  it("ordena grupos e treinos, e separa quem não está na lista", () => {
    const { groups, archived } = groupByStudent(
      [
        workout("lib"),
        workout("b2", { student: ["s2", "Bruno", ""], sort: 1 }),
        workout("b1", { student: ["s2", "Bruno", ""], created: "2026-02-01" }),
        workout("b0", { student: ["s2", "Bruno", ""], created: "2026-01-01" }),
        workout("al", { student: ["s1", "Álvaro", ""] }),
        workout("old", { student: ["s9", "Saiu", ""] }),
      ],
      students
    );
    expect(groups.map((g) => g.student.id)).toEqual(["s1", "s2"]);
    expect(ids(groups[1].workouts)).toEqual(["b0", "b1", "b2"]);
    expect(ids(archived)).toEqual(["old"]);
  });
});

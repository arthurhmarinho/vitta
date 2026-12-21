import { describe, expect, it } from "vitest";
import { createInviteSchema, redeemInviteSchema } from "@/lib/schemas/invites";
import { updateStudentLinkSchema } from "@/lib/schemas/students";
import { createExerciseSchema, updateExerciseSchema } from "@/lib/schemas/exercises";
import {
  assignWorkoutSchema,
  createWorkoutSchema,
  updateWorkoutSchema,
} from "@/lib/schemas/workouts";
import { generateInviteCode } from "@/lib/api/invite-code";

const UUID = "11111111-1111-4111-8111-111111111111";

describe("domain schemas", () => {
  it("generateInviteCode produces 8 safe alphanumeric characters", () => {
    const code = generateInviteCode();
    expect(code).toMatch(/^[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{8}$/);
  });

  it("validates createInviteSchema defaults and bounds", () => {
    expect(createInviteSchema.parse({})).toEqual({
      expires_in_days: 7,
      max_uses: 1,
    });
    expect(createInviteSchema.safeParse({ expires_in_days: 0 }).success).toBe(false);
    expect(createInviteSchema.safeParse({ max_uses: 101 }).success).toBe(false);
  });

  it("normalizes redeemInviteSchema code to uppercase", () => {
    expect(redeemInviteSchema.parse({ code: "  abcd2345 " })).toEqual({
      code: "ABCD2345",
    });
    expect(redeemInviteSchema.safeParse({ code: "AB" }).success).toBe(false);
    expect(redeemInviteSchema.safeParse({ code: "AB-CD12" }).success).toBe(false);
  });

  it("validates updateStudentLinkSchema strictly", () => {
    expect(updateStudentLinkSchema.safeParse({}).success).toBe(false);
    expect(updateStudentLinkSchema.safeParse({ weekly_goal: 8 }).success).toBe(false);
    expect(
      updateStudentLinkSchema.safeParse({ weekly_goal: 4, extra: true }).success
    ).toBe(false);
    expect(
      updateStudentLinkSchema.parse({ weekly_goal: 5, status: "archived" })
    ).toEqual({ weekly_goal: 5, status: "archived" });
  });

  it("validates exercise schemas", () => {
    expect(
      createExerciseSchema.safeParse({ name: "A", muscle_group: "Costas" }).success
    ).toBe(false);
    expect(
      createExerciseSchema.parse({
        name: "  Agachamento livre  ",
        muscle_group: "Quadríceps",
      })
    ).toMatchObject({ name: "Agachamento livre", muscle_group: "Quadríceps" });
    expect(updateExerciseSchema.safeParse({}).success).toBe(false);
  });

  it("validates workout create, update and assign schemas", () => {
    expect(
      createWorkoutSchema.safeParse({ title: "A", exercises: [] }).success
    ).toBe(false);

    const parsed = createWorkoutSchema.parse({
      title: "Inferiores A",
      student_id: UUID,
      exercises: [
        {
          exercise_id: UUID,
          target_sets: 4,
          target_reps: 8,
          target_load_kg: 80,
          target_rpe: 8,
          rest_seconds: 120,
        },
      ],
    });
    expect(parsed.is_active).toBe(true);
    expect(parsed.sort_order).toBe(0);

    expect(updateWorkoutSchema.safeParse({}).success).toBe(false);
    expect(updateWorkoutSchema.safeParse({ title: "Novo título" }).success).toBe(true);

    expect(assignWorkoutSchema.safeParse({ student_id: "bad-id" }).success).toBe(false);
    expect(assignWorkoutSchema.safeParse({ student_id: UUID }).success).toBe(true);
  });
});

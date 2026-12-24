import { z } from "zod";
import { uuidSchema } from "@/lib/schemas/common";

export const workoutExerciseInputSchema = z
  .object({
    exercise_id: uuidSchema,
    sort_order: z.number().int().min(0).max(100).optional(),
    target_sets: z
      .number()
      .int("Séries deve ser um número inteiro.")
      .min(1, "Mínimo de 1 série.")
      .max(30, "Máximo de 30 séries."),
    target_reps: z
      .number()
      .int("Repetições deve ser um número inteiro.")
      .min(1, "Mínimo de 1 repetição.")
      .max(100, "Máximo de 100 repetições."),
    target_load_kg: z
      .number()
      .min(0, "Carga não pode ser negativa.")
      .max(1000, "Carga máxima de 1000 kg.")
      .nullable()
      .optional(),
    target_rpe: z
      .number()
      .int("PSE deve ser um número inteiro.")
      .min(1, "PSE mínimo é 1.")
      .max(10, "PSE máximo é 10.")
      .nullable()
      .optional(),
    rest_seconds: z
      .number()
      .int("Descanso deve ser um número inteiro.")
      .min(0, "Descanso não pode ser negativo.")
      .max(600, "Descanso máximo de 600s.")
      .nullable()
      .optional(),
    notes: z
      .string()
      .trim()
      .max(300, "Nota deve ter no máximo 300 caracteres.")
      .nullable()
      .optional(),
  })
  .strict();

export const updateWorkoutExerciseSchema = workoutExerciseInputSchema.omit({
  exercise_id: true,
  sort_order: true,
});

export const createWorkoutSchema = z
  .object({
    title: z
      .string()
      .trim()
      .min(1, "Informe o título do treino.")
      .max(120, "Título deve ter no máximo 120 caracteres."),
    student_id: uuidSchema.nullable().optional(),
    coach_note: z
      .string()
      .trim()
      .max(500, "Recado deve ter no máximo 500 caracteres.")
      .nullable()
      .optional(),
    estimated_minutes: z
      .number()
      .int("Duração deve ser um número inteiro.")
      .min(5, "Duração mínima de 5 minutos.")
      .max(300, "Duração máxima de 300 minutos.")
      .nullable()
      .optional(),
    sort_order: z.number().int().min(0).max(100).default(0),
    is_active: z.boolean().default(true),
    exercises: z
      .array(workoutExerciseInputSchema)
      .min(1, "Adicione ao menos 1 exercício.")
      .max(30, "Máximo de 30 exercícios por treino."),
  })
  .strict();

export const updateWorkoutSchema = z
  .object({
    title: z
      .string()
      .trim()
      .min(1, "Informe o título do treino.")
      .max(120, "Título deve ter no máximo 120 caracteres.")
      .optional(),
    student_id: uuidSchema.nullable().optional(),
    coach_note: z
      .string()
      .trim()
      .max(500, "Recado deve ter no máximo 500 caracteres.")
      .nullable()
      .optional(),
    estimated_minutes: z
      .number()
      .int("Duração deve ser um número inteiro.")
      .min(5, "Duração mínima de 5 minutos.")
      .max(300, "Duração máxima de 300 minutos.")
      .nullable()
      .optional(),
    sort_order: z.number().int().min(0).max(100).optional(),
    is_active: z.boolean().optional(),
    exercises: z
      .array(workoutExerciseInputSchema)
      .min(1, "Adicione ao menos 1 exercício.")
      .max(30, "Máximo de 30 exercícios por treino.")
      .optional(),
  })
  .strict()
  .refine(
    (data) =>
      data.title !== undefined ||
      data.student_id !== undefined ||
      data.coach_note !== undefined ||
      data.estimated_minutes !== undefined ||
      data.sort_order !== undefined ||
      data.is_active !== undefined ||
      data.exercises !== undefined,
    {
      message: "Informe ao menos um campo para atualizar.",
    }
  );

export const assignWorkoutSchema = z
  .object({
    student_id: uuidSchema,
    title: z
      .string()
      .trim()
      .min(1, "Informe o título do treino.")
      .max(120, "Título deve ter no máximo 120 caracteres.")
      .optional(),
    coach_note: z
      .string()
      .trim()
      .max(500, "Recado deve ter no máximo 500 caracteres.")
      .nullable()
      .optional(),
  })
  .strict();

export type WorkoutExerciseInput = z.infer<typeof workoutExerciseInputSchema>;
export type CreateWorkoutInput = z.infer<typeof createWorkoutSchema>;
export type UpdateWorkoutInput = z.infer<typeof updateWorkoutSchema>;
export type AssignWorkoutInput = z.infer<typeof assignWorkoutSchema>;

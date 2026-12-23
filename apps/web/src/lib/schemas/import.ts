import { z } from "zod";
import { uuidSchema } from "@/lib/schemas/common";

export const MUSCLE_GROUPS = ["Pernas", "Peito", "Costas", "Ombros", "Braços", "Core"] as const;

export const previewImportSchema = z
  .object({
    text: z.string().min(1, "Cole o texto dos treinos.").max(100_000, "Texto grande demais."),
    student_id: uuidSchema.optional(),
  })
  .strict();

const isRealDate = (value: string) => {
  const date = new Date(`${value}T00:00:00Z`);
  return !Number.isNaN(date.getTime()) && date.toISOString().slice(0, 10) === value;
};

// .default(null): o app Android omite campos nulos no JSON.
const importSetSchema = z
  .object({
    exercise_id: uuidSchema,
    load_kg: z.number().min(0).max(1000),
    reps: z.number().int().min(0).max(200),
    rpe: z.number().int().min(1).max(10).nullable().default(null),
    notes: z.string().trim().max(300).nullable().default(null),
  })
  .strict();

export const importSchema = z
  .object({
    import_id: uuidSchema,
    student_id: uuidSchema.optional(),
    new_exercises: z
      .array(
        z
          .object({
            id: uuidSchema,
            name: z.string().trim().min(2).max(120),
            muscle_group: z.enum(MUSCLE_GROUPS),
          })
          .strict()
      )
      .max(100),
    sessions: z
      .array(
        z
          .object({
            id: uuidSchema,
            date: z.string().regex(/^\d{4}-\d{2}-\d{2}$/).refine(isRealDate, "Data inválida."),
            title: z.string().trim().min(1).max(120),
            workout_id: uuidSchema.nullable().default(null),
            sets: z.array(importSetSchema).min(1).max(200),
          })
          .strict()
      )
      .min(1)
      .max(200),
  })
  .strict();

export type ImportInput = z.infer<typeof importSchema>;

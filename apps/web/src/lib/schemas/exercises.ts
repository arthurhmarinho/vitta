import { z } from "zod";

export const createExerciseSchema = z
  .object({
    name: z
      .string()
      .trim()
      .min(2, "Nome deve ter pelo menos 2 caracteres.")
      .max(120, "Nome deve ter no máximo 120 caracteres."),
    muscle_group: z
      .string()
      .trim()
      .min(2, "Grupo muscular deve ter pelo menos 2 caracteres.")
      .max(60, "Grupo muscular deve ter no máximo 60 caracteres."),
    equipment: z
      .string()
      .trim()
      .max(80, "Equipamento deve ter no máximo 80 caracteres.")
      .nullable()
      .optional(),
    notes: z
      .string()
      .trim()
      .max(500, "Notas devem ter no máximo 500 caracteres.")
      .nullable()
      .optional(),
  })
  .strict();

export const updateExerciseSchema = z
  .object({
    name: z
      .string()
      .trim()
      .min(2, "Nome deve ter pelo menos 2 caracteres.")
      .max(120, "Nome deve ter no máximo 120 caracteres.")
      .optional(),
    muscle_group: z
      .string()
      .trim()
      .min(2, "Grupo muscular deve ter pelo menos 2 caracteres.")
      .max(60, "Grupo muscular deve ter no máximo 60 caracteres.")
      .optional(),
    equipment: z
      .string()
      .trim()
      .max(80, "Equipamento deve ter no máximo 80 caracteres.")
      .nullable()
      .optional(),
    notes: z
      .string()
      .trim()
      .max(500, "Notas devem ter no máximo 500 caracteres.")
      .nullable()
      .optional(),
  })
  .strict()
  .refine(
    (data) =>
      data.name !== undefined ||
      data.muscle_group !== undefined ||
      data.equipment !== undefined ||
      data.notes !== undefined,
    {
      message: "Informe ao menos um campo para atualizar.",
    }
  );

export type CreateExerciseInput = z.infer<typeof createExerciseSchema>;
export type UpdateExerciseInput = z.infer<typeof updateExerciseSchema>;

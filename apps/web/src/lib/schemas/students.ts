import { z } from "zod";

export const studentStatusSchema = z.enum(["active", "archived"]);

export const updateStudentLinkSchema = z
  .object({
    weekly_goal: z
      .number()
      .int("Meta semanal deve ser um número inteiro.")
      .min(1, "Meta mínima de 1 treino por semana.")
      .max(7, "Meta máxima de 7 treinos por semana.")
      .optional(),
    notes: z
      .string()
      .trim()
      .max(500, "Notas devem ter no máximo 500 caracteres.")
      .nullable()
      .optional(),
    status: studentStatusSchema.optional(),
  })
  .strict()
  .refine(
    (data) =>
      data.weekly_goal !== undefined ||
      data.notes !== undefined ||
      data.status !== undefined,
    {
      message: "Informe ao menos um campo para atualizar (weekly_goal, notes ou status).",
    }
  );

export type UpdateStudentLinkInput = z.infer<typeof updateStudentLinkSchema>;

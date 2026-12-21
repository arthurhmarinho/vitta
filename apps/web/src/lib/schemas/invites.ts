import { z } from "zod";

export const createInviteSchema = z
  .object({
    expires_in_days: z
      .number()
      .int("Use um número inteiro de dias.")
      .min(1, "Validade mínima de 1 dia.")
      .max(90, "Validade máxima de 90 dias.")
      .default(7),
    max_uses: z
      .number()
      .int("Use um número inteiro de usos.")
      .min(1, "Mínimo de 1 uso.")
      .max(100, "Máximo de 100 usos.")
      .default(1),
  })
  .strict();

export const redeemInviteSchema = z
  .object({
    code: z
      .string()
      .trim()
      .transform((value) => value.toUpperCase())
      .refine((value) => /^[A-Z0-9]{6,12}$/.test(value), {
        message: "Código de convite deve ter entre 6 e 12 letras ou números.",
      }),
  })
  .strict();

export type CreateInviteInput = z.infer<typeof createInviteSchema>;
export type RedeemInviteInput = z.infer<typeof redeemInviteSchema>;

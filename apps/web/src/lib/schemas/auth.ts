import { z } from "zod";

export const userRoleSchema = z.enum(["coach", "student"]);

export const loginSchema = z.object({
  email: z.string().trim().email("Informe um e-mail válido."),
  password: z.string().min(6, "A senha deve ter pelo menos 6 caracteres."),
});

export const signupSchema = z.object({
  fullName: z
    .string()
    .trim()
    .min(2, "Informe seu nome completo.")
    .max(80, "Nome muito longo (máx. 80 caracteres)."),
  email: z.string().trim().email("Informe um e-mail válido."),
  password: z.string().min(6, "A senha deve ter pelo menos 6 caracteres."),
  role: userRoleSchema,
});

export const handleSchema = z
  .string()
  .trim()
  .regex(
    /^[a-z0-9_]{3,24}$/,
    "Handle deve ter 3 a 24 caracteres (letras minúsculas, números ou _)."
  );

export const avatarUrlSchema = z
  .string()
  .trim()
  .url("URL de avatar inválida.")
  .refine((value) => value.startsWith("https://"), {
    message: "A URL do avatar deve usar HTTPS.",
  });

export const updateProfileSchema = z
  .object({
    full_name: z
      .string()
      .trim()
      .min(2, "Nome deve ter pelo menos 2 caracteres.")
      .max(80, "Nome muito longo (máx. 80 caracteres).")
      .optional(),
    handle: handleSchema.nullable().optional(),
    avatar_url: avatarUrlSchema.nullable().optional(),
  })
  .strict()
  .refine(
    (data) =>
      data.full_name !== undefined ||
      data.handle !== undefined ||
      data.avatar_url !== undefined,
    {
      message:
        "Informe ao menos um campo para atualizar (full_name, handle ou avatar_url).",
    }
  );

export type LoginInput = z.infer<typeof loginSchema>;
export type SignupInput = z.infer<typeof signupSchema>;
export type UpdateProfileInput = z.infer<typeof updateProfileSchema>;

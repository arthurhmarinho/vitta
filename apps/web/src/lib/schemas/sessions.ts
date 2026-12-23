import { z } from "zod";
import { uuidSchema } from "@/lib/schemas/common";

const isoDatetimeSchema = z.string().datetime({
  offset: true,
  message: "Data/hora inválida (use ISO-8601).",
});

export const sessionSetInputSchema = z.object({
  id: uuidSchema,
  exercise_id: uuidSchema,
  set_number: z.number().int().min(1).max(50),
  load_kg: z.number().min(0).max(1000),
  reps: z.number().int().min(0).max(200),
  rpe: z.number().int().min(1).max(10).nullable().optional(),
  notes: z.string().trim().max(300).nullable().optional(),
  performed_at: isoDatetimeSchema,
});

export const sessionSyncItemSchema = z
  .object({
    id: uuidSchema,
    workout_id: uuidSchema.nullable().optional(),
    title: z.string().trim().min(1).max(120),
    started_at: isoDatetimeSchema,
    completed_at: isoDatetimeSchema.nullable().optional(),
    notes: z.string().trim().max(500).nullable().optional(),
    pain_flag: z.boolean().optional().default(false),
    pain_note: z.string().trim().max(300).nullable().optional(),
    sets: z.array(sessionSetInputSchema).min(1).max(200),
  })
  .refine(
    (item) => {
      if (!item.completed_at) return true;
      return Date.parse(item.completed_at) >= Date.parse(item.started_at);
    },
    {
      message: "completed_at não pode ser anterior a started_at.",
      path: ["completed_at"],
    }
  );

export const syncSessionsSchema = z.object({
  sessions: z.array(sessionSyncItemSchema).min(1).max(20),
});

export const listSessionsQuerySchema = z.object({
  limit: z.coerce.number().int().min(1).max(50).default(20),
  offset: z.coerce.number().int().min(0).default(0),
  student_id: uuidSchema.optional(),
  include_sets: z
    .enum(["true", "false"])
    .optional()
    .transform((value) => value === "true"),
});

export type SessionSetInput = z.infer<typeof sessionSetInputSchema>;
export type SessionSyncItem = z.infer<typeof sessionSyncItemSchema>;
export type SyncSessionsInput = z.infer<typeof syncSessionsSchema>;
export type ListSessionsQuery = z.infer<typeof listSessionsQuerySchema>;

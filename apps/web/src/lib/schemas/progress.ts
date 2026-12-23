import { z } from "zod";
import { uuidSchema } from "@/lib/schemas/common";

export const progressQuerySchema = z.object({
  student_id: uuidSchema.optional(),
  weeks: z.coerce.number().int().min(4).max(520).default(8),
  exercise_id: uuidSchema.optional(),
});

export type ProgressQuery = z.infer<typeof progressQuerySchema>;

import { z } from "zod";

export const uuidSchema = z.string().uuid("ID inválido.");

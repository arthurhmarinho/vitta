import { getAuthenticatedClient } from "@/lib/api/auth";
import { apiError, ok } from "@/lib/api/response";
import { uuidSchema } from "@/lib/schemas/common";

export async function DELETE(request: Request, { params }: { params: Promise<{ id: string }> }) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const { id } = await params;
  if (!uuidSchema.safeParse(id).success) {
    return apiError(400, "VALIDATION_ERROR", "ID inválido.");
  }

  const { data, error } = await ctx.supabase
    .from("workout_sessions")
    .delete()
    .eq("import_id", id)
    .eq("imported_by", ctx.user.id)
    .select("id");

  if (error) {
    return apiError(500, "IMPORT_UNDO_FAILED", "Não foi possível desfazer a importação.");
  }

  return ok({ deleted: data?.length ?? 0 });
}

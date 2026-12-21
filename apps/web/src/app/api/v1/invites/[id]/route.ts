import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";
import { apiError, ok } from "@/lib/api/response";
import { uuidSchema } from "@/lib/schemas/common";

type RouteContext = {
  params: Promise<{ id: string }>;
};

export async function DELETE(request: Request, context: RouteContext) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const forbidden = await requireCoach(ctx);
  if (forbidden) return forbidden;

  const { id } = await context.params;
  if (!uuidSchema.safeParse(id).success) {
    return apiError(400, "INVALID_ID", "ID de convite inválido.");
  }

  const { data: deleted, error } = await ctx.supabase
    .from("coach_invites")
    .delete()
    .eq("id", id)
    .eq("coach_id", ctx.user.id)
    .select("id")
    .maybeSingle();

  if (error) {
    return apiError(500, "INVITE_DELETE_FAILED", "Não foi possível revogar o convite.");
  }

  if (!deleted) {
    return apiError(404, "INVITE_NOT_FOUND", "Convite não encontrado.");
  }

  return ok({ deleted: true });
}

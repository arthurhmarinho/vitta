import { getAuthenticatedClient } from "@/lib/api/auth";
import { apiError, ok, parseJsonBody } from "@/lib/api/response";
import { redeemInviteSchema } from "@/lib/schemas/invites";

function mapRedeemError(message: string) {
  if (message.includes("Convite não encontrado")) {
    return apiError(404, "INVITE_NOT_FOUND", "Convite não encontrado.");
  }
  if (message.includes("Convite expirado")) {
    return apiError(410, "INVITE_EXPIRED", "Este convite expirou.");
  }
  if (message.includes("Convite esgotado")) {
    return apiError(409, "INVITE_EXHAUSTED", "Este convite já atingiu o limite de usos.");
  }
  if (message.includes("Vínculo já ativo")) {
    return apiError(409, "ALREADY_LINKED", "Você já está vinculado a este coach.");
  }
  if (message.includes("próprio convite")) {
    return apiError(400, "SELF_INVITE", "Você não pode resgatar seu próprio convite.");
  }
  if (message.includes("Código de convite inválido")) {
    return apiError(400, "INVALID_CODE", "Código de convite inválido.");
  }

  return apiError(400, "INVITE_REDEEM_FAILED", "Não foi possível resgatar o convite.");
}

export async function POST(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const body = await parseJsonBody(request, redeemInviteSchema);
  if (!body.ok) {
    return body.response;
  }

  const { data: link, error } = await ctx.supabase.rpc("redeem_coach_invite", {
    p_code: body.data.code,
  });

  if (error) {
    return mapRedeemError(error.message ?? "");
  }

  return ok({ link });
}

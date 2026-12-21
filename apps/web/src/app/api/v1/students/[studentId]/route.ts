import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";
import { apiError, ok, parseJsonBody } from "@/lib/api/response";
import { uuidSchema } from "@/lib/schemas/common";
import { updateStudentLinkSchema } from "@/lib/schemas/students";

type RouteContext = {
  params: Promise<{ studentId: string }>;
};

export async function PATCH(request: Request, context: RouteContext) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const forbidden = await requireCoach(ctx);
  if (forbidden) return forbidden;

  const { studentId } = await context.params;
  if (!uuidSchema.safeParse(studentId).success) {
    return apiError(400, "INVALID_ID", "ID de aluno inválido.");
  }

  const body = await parseJsonBody(request, updateStudentLinkSchema);
  if (!body.ok) {
    return body.response;
  }

  const updates: {
    weekly_goal?: number;
    notes?: string | null;
    status?: "active" | "archived";
  } = {};

  if (body.data.weekly_goal !== undefined) {
    updates.weekly_goal = body.data.weekly_goal;
  }
  if (body.data.notes !== undefined) {
    updates.notes = body.data.notes;
  }
  if (body.data.status !== undefined) {
    updates.status = body.data.status;
  }

  const { data: student, error } = await ctx.supabase
    .from("coach_students")
    .update(updates)
    .eq("coach_id", ctx.user.id)
    .eq("student_id", studentId)
    .select("id, coach_id, student_id, status, weekly_goal, notes, created_at, updated_at")
    .maybeSingle();

  if (error) {
    return apiError(500, "STUDENT_UPDATE_FAILED", "Não foi possível atualizar o aluno.");
  }

  if (!student) {
    return apiError(404, "STUDENT_NOT_FOUND", "Aluno não encontrado na sua turma.");
  }

  return ok({ student });
}

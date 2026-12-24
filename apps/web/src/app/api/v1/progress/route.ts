import { getAuthenticatedClient } from "@/lib/api/auth";
import { loadStudentProgress } from "@/lib/api/progress-loader";
import { apiError, ok } from "@/lib/api/response";
import { progressQuerySchema } from "@/lib/schemas/progress";

export async function GET(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const url = new URL(request.url);
  const parsedQuery = progressQuerySchema.safeParse({
    student_id: url.searchParams.get("student_id") ?? undefined,
    weeks: url.searchParams.get("weeks") ?? undefined,
    exercise_id: url.searchParams.get("exercise_id") ?? undefined,
  });

  if (!parsedQuery.success) {
    return apiError(
      400,
      "VALIDATION_ERROR",
      "Parâmetros de consulta inválidos.",
      parsedQuery.error.flatten().fieldErrors
    );
  }

  const {
    student_id: requestedStudentId,
    weeks,
    exercise_id: exerciseIdFilter,
  } = parsedQuery.data;

  const { data: meProfile, error: meError } = await ctx.supabase
    .from("profiles")
    .select("id, role, full_name, handle, avatar_url")
    .eq("id", ctx.user.id)
    .maybeSingle();

  if (meError) {
    return apiError(500, "PROFILE_FETCH_FAILED", "Não foi possível carregar o perfil.");
  }

  const role = meProfile?.role ?? "student";
  let targetStudentId = ctx.user.id;
  let weeklyGoal = 4;

  if (role === "student") {
    if (requestedStudentId && requestedStudentId !== ctx.user.id) {
      return apiError(
        403,
        "FORBIDDEN",
        "Alunos só podem consultar o próprio progresso."
      );
    }

    const { data: link } = await ctx.supabase
      .from("coach_students")
      .select("weekly_goal")
      .eq("student_id", ctx.user.id)
      .eq("status", "active")
      .order("updated_at", { ascending: false })
      .limit(1)
      .maybeSingle();

    weeklyGoal = link?.weekly_goal ?? 4;
  } else {
    if (!requestedStudentId) {
      return apiError(
        400,
        "MISSING_STUDENT_ID",
        "Informe student_id para consultar o progresso do aluno."
      );
    }

    const { data: link, error: linkError } = await ctx.supabase
      .from("coach_students")
      .select("weekly_goal, status")
      .eq("coach_id", ctx.user.id)
      .eq("student_id", requestedStudentId)
      .eq("status", "active")
      .maybeSingle();

    if (linkError) {
      return apiError(500, "LINK_FETCH_FAILED", "Não foi possível validar o vínculo.");
    }

    if (!link) {
      return apiError(
        403,
        "STUDENT_NOT_LINKED",
        "Este aluno não está vinculado à sua turma."
      );
    }

    targetStudentId = requestedStudentId;
    weeklyGoal = link.weekly_goal;
  }

  const studentProfile =
    targetStudentId === ctx.user.id
      ? meProfile
      : (
          await ctx.supabase
            .from("profiles")
            .select("id, full_name, handle, avatar_url")
            .eq("id", targetStudentId)
            .maybeSingle()
        ).data;

  const { data: progress, error: progressError } = await loadStudentProgress(
    ctx.supabase,
    {
      id: targetStudentId,
      full_name: studentProfile?.full_name?.trim() || "Aluno",
      handle: studentProfile?.handle ?? null,
      avatar_url: studentProfile?.avatar_url ?? null,
      weekly_goal: weeklyGoal,
    },
    weeks,
    exerciseIdFilter
  );

  if (!progress) {
    return apiError(500, "PROGRESS_FETCH_FAILED", progressError ?? "Não foi possível carregar o progresso.");
  }

  return ok(progress);
}

import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";
import { apiError, ok } from "@/lib/api/response";

export async function GET(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const forbidden = await requireCoach(ctx);
  if (forbidden) return forbidden;

  const url = new URL(request.url);
  const statusParam = url.searchParams.get("status") ?? "active";
  if (statusParam !== "active" && statusParam !== "archived" && statusParam !== "all") {
    return apiError(400, "INVALID_STATUS", "Filtro de status inválido. Use active, archived ou all.");
  }

  let query = ctx.supabase
    .from("coach_students")
    .select("id, student_id, status, weekly_goal, notes, created_at")
    .eq("coach_id", ctx.user.id)
    .order("created_at", { ascending: false });

  if (statusParam !== "all") {
    query = query.eq("status", statusParam);
  }

  const { data: links, error: linksError } = await query;
  if (linksError) {
    return apiError(500, "STUDENTS_FETCH_FAILED", "Não foi possível carregar os alunos.");
  }

  if (!links || links.length === 0) {
    return ok({ students: [] });
  }

  const studentIds = links.map((link) => link.student_id);

  const [profilesRes, workoutsRes] = await Promise.all([
    ctx.supabase
      .from("profiles")
      .select("id, full_name, handle, avatar_url")
      .in("id", studentIds),
    ctx.supabase
      .from("workouts")
      .select("student_id")
      .eq("coach_id", ctx.user.id)
      .eq("is_active", true)
      .in("student_id", studentIds),
  ]);

  if (profilesRes.error || workoutsRes.error) {
    return apiError(500, "STUDENTS_FETCH_FAILED", "Não foi possível carregar os dados da turma.");
  }

  const profileMap = new Map(
    (profilesRes.data ?? []).map((p) => [p.id, p])
  );
  const workoutCountMap = new Map<string, number>();
  for (const w of workoutsRes.data ?? []) {
    if (w.student_id) {
      workoutCountMap.set(w.student_id, (workoutCountMap.get(w.student_id) ?? 0) + 1);
    }
  }

  const students = links.map((link) => {
    const profile = profileMap.get(link.student_id);
    return {
      link_id: link.id,
      student_id: link.student_id,
      status: link.status,
      weekly_goal: link.weekly_goal,
      notes: link.notes,
      created_at: link.created_at,
      profile: {
        id: link.student_id,
        full_name: profile?.full_name ?? "Aluno",
        handle: profile?.handle ?? null,
        avatar_url: profile?.avatar_url ?? null,
      },
      active_workouts_count: workoutCountMap.get(link.student_id) ?? 0,
    };
  });

  return ok({ students });
}

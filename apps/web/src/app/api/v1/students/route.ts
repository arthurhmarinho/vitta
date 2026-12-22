import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";
import { apiError, ok } from "@/lib/api/response";
import {
  computeStudentAlertStatus,
  sortByAlertPriority,
  type RosterSessionInput,
} from "@/lib/roster-status";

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
  const thirtyDaysAgoIso = new Date(Date.now() - 30 * 86_400_000).toISOString();

  const [profilesRes, workoutsRes, sessionsRes] = await Promise.all([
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
    ctx.supabase
      .from("workout_sessions")
      .select("student_id, started_at, completed_at, pain_flag, pain_note")
      .in("student_id", studentIds)
      .not("completed_at", "is", null)
      .gte("started_at", thirtyDaysAgoIso)
      .order("started_at", { ascending: false }),
  ]);

  if (profilesRes.error || workoutsRes.error || sessionsRes.error) {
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
  const sessionsByStudent = new Map<string, RosterSessionInput[]>();
  for (const s of sessionsRes.data ?? []) {
    const list = sessionsByStudent.get(s.student_id) ?? [];
    list.push({
      started_at: s.started_at,
      completed_at: s.completed_at,
      pain_flag: Boolean(s.pain_flag),
      pain_note: s.pain_note,
    });
    sessionsByStudent.set(s.student_id, list);
  }

  const now = new Date();
  const students = sortByAlertPriority(
    links.map((link) => {
      const profile = profileMap.get(link.student_id);
      const alert = computeStudentAlertStatus(
        sessionsByStudent.get(link.student_id) ?? [],
        link.weekly_goal,
        link.created_at,
        now
      );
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
        ...alert,
      };
    })
  );

  return ok({ students });
}

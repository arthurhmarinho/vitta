import { getAuthenticatedClient, requireCoach } from "@/lib/api/auth";
import { apiError, created, ok, parseJsonBody } from "@/lib/api/response";
import { createExerciseSchema } from "@/lib/schemas/exercises";

function escapeIlike(value: string): string {
  return value.replaceAll("\\", "\\\\").replaceAll("%", "\\%").replaceAll("_", "\\_");
}

export async function GET(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const url = new URL(request.url);
  const q = url.searchParams.get("q")?.trim();
  const muscleGroup = url.searchParams.get("muscle_group")?.trim();

  let query = ctx.supabase
    .from("exercises")
    .select("id, coach_id, name, muscle_group, equipment, notes, created_at, updated_at")
    .order("muscle_group", { ascending: true })
    .order("name", { ascending: true });

  // O RLS mostra ao coach os exercícios dos alunos; eles não entram na biblioteca.
  const { data: profile, error: profileError } = await ctx.supabase
    .from("profiles")
    .select("role")
    .eq("id", ctx.user.id)
    .maybeSingle();
  if (profileError) {
    return apiError(500, "PROFILE_FETCH_FAILED", "Não foi possível carregar o perfil.");
  }
  if (profile?.role === "coach") {
    query = query.or(`coach_id.is.null,coach_id.eq.${ctx.user.id}`);
  }

  if (q) {
    query = query.ilike("name", `%${escapeIlike(q)}%`);
  }

  if (muscleGroup) {
    query = query.eq("muscle_group", muscleGroup);
  }

  const { data: exercises, error } = await query;
  if (error) {
    return apiError(500, "EXERCISES_FETCH_FAILED", "Não foi possível carregar os exercícios.");
  }

  return ok({ exercises: exercises ?? [] });
}

export async function POST(request: Request) {
  const ctx = await getAuthenticatedClient(request);
  if (!ctx) {
    return apiError(401, "UNAUTHORIZED", "Autenticação necessária.");
  }

  const forbidden = await requireCoach(ctx);
  if (forbidden) return forbidden;

  const body = await parseJsonBody(request, createExerciseSchema);
  if (!body.ok) {
    return body.response;
  }

  const { data: exercise, error } = await ctx.supabase
    .from("exercises")
    .insert({
      coach_id: ctx.user.id,
      name: body.data.name,
      muscle_group: body.data.muscle_group,
      equipment: body.data.equipment ?? null,
      notes: body.data.notes ?? null,
    })
    .select("id, coach_id, name, muscle_group, equipment, notes, created_at, updated_at")
    .single();

  if (error) {
    if (error.code === "23505") {
      return apiError(409, "EXERCISE_EXISTS", "Já existe um exercício com este nome.");
    }
    return apiError(500, "EXERCISE_CREATE_FAILED", "Não foi possível criar o exercício.");
  }

  return created({ exercise });
}

export type StudentAlertStatus = "pain" | "idle" | "ok";

export type RosterSessionInput = {
  started_at: string;
  completed_at: string | null;
  pain_flag: boolean;
  pain_note: string | null;
};

export type StudentAlertSummary = {
  sessions_this_week: number;
  last_session_at: string | null;
  latest_pain_note: string | null;
  alert_status: StudentAlertStatus;
};

const DAY_MS = 86_400_000;
const WEEK_MS = 7 * DAY_MS;
const IDLE_THRESHOLD_MS = 4 * DAY_MS;

export const ALERT_PRIORITY: Record<StudentAlertStatus, number> = {
  pain: 0,
  idle: 1,
  ok: 2,
};

export function computeStudentAlertStatus(
  sessions: RosterSessionInput[],
  weeklyGoal: number,
  linkedAt: string,
  now: Date = new Date()
): StudentAlertSummary {
  void weeklyGoal;
  const nowMs = now.getTime();
  const sevenDaysAgoMs = nowMs - WEEK_MS;

  const completed = sessions
    .filter((s) => Boolean(s.completed_at) && Number.isFinite(Date.parse(s.started_at)))
    .slice()
    .sort((a, b) => Date.parse(b.started_at) - Date.parse(a.started_at));

  const sessionsThisWeek = completed.filter(
    (s) => Date.parse(s.started_at) >= sevenDaysAgoMs
  );

  const lastSession = completed[0] ?? null;
  const lastSessionAt = lastSession ? lastSession.started_at : null;
  const lastSessionMs = lastSession ? Date.parse(lastSession.started_at) : null;

  const recentPainSession = sessionsThisWeek.find((s) => s.pain_flag);
  const latestPainNote = recentPainSession
    ? recentPainSession.pain_note?.trim() || "Dor reportada"
    : null;

  let alertStatus: StudentAlertStatus;
  if (latestPainNote !== null) {
    alertStatus = "pain";
  } else if (lastSessionMs === null) {
    const linkedAtMs = Date.parse(linkedAt);
    alertStatus =
      Number.isFinite(linkedAtMs) && nowMs - linkedAtMs >= IDLE_THRESHOLD_MS
        ? "idle"
        : "ok";
  } else if (nowMs - lastSessionMs >= IDLE_THRESHOLD_MS) {
    alertStatus = "idle";
  } else {
    alertStatus = "ok";
  }

  return {
    sessions_this_week: sessionsThisWeek.length,
    last_session_at: lastSessionAt,
    latest_pain_note: latestPainNote,
    alert_status: alertStatus,
  };
}

export function sortByAlertPriority<
  T extends { alert_status: StudentAlertStatus; last_session_at: string | null },
>(items: T[]): T[] {
  return items.slice().sort((a, b) => {
    const priorityDiff = ALERT_PRIORITY[a.alert_status] - ALERT_PRIORITY[b.alert_status];
    if (priorityDiff !== 0) return priorityDiff;

    const aTime = a.last_session_at ? Date.parse(a.last_session_at) : 0;
    const bTime = b.last_session_at ? Date.parse(b.last_session_at) : 0;
    return aTime - bTime;
  });
}

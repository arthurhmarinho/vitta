import type { ParsedSet, ParseIssue } from "@/lib/import/parse-workout-text";
import type { CatalogExercise, ExerciseMatch } from "@/lib/import/match-exercise";

export type PreviewExercise = ExerciseMatch & { raw_name: string };

export type PreviewSession = {
  id: string;
  date: string;
  title: string;
  sender: string | null;
  workout_id: string | null;
  duplicate: boolean;
  exercises: { key: string; raw_name: string; sets: ParsedSet[] }[];
};

export type ImportPreview = {
  import_id: string;
  sessions: PreviewSession[];
  exercises: PreviewExercise[];
  catalog: CatalogExercise[];
  issues: ParseIssue[];
};

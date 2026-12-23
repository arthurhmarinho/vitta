export type UserRole = "coach" | "student";
export type CoachStudentStatus = "active" | "archived";

export type ProfileRow = {
  id: string;
  role: UserRole;
  full_name: string;
  handle: string | null;
  avatar_url: string | null;
  created_at: string;
  updated_at: string;
};

export type CoachStudentRow = {
  id: string;
  coach_id: string;
  student_id: string;
  status: CoachStudentStatus;
  weekly_goal: number;
  notes: string | null;
  created_at: string;
  updated_at: string;
};

export type CoachInviteRow = {
  id: string;
  coach_id: string;
  code: string;
  expires_at: string;
  max_uses: number;
  uses_count: number;
  created_at: string;
};

export type ExerciseRow = {
  id: string;
  coach_id: string | null;
  name: string;
  muscle_group: string;
  equipment: string | null;
  notes: string | null;
  created_at: string;
  updated_at: string;
};

export type WorkoutRow = {
  id: string;
  coach_id: string;
  student_id: string | null;
  title: string;
  coach_note: string | null;
  estimated_minutes: number | null;
  sort_order: number;
  is_active: boolean;
  created_at: string;
  updated_at: string;
};

export type WorkoutExerciseRow = {
  id: string;
  workout_id: string;
  exercise_id: string;
  sort_order: number;
  target_sets: number;
  target_reps: number;
  target_load_kg: number | null;
  target_rpe: number | null;
  rest_seconds: number | null;
  notes: string | null;
  created_at: string;
  updated_at: string;
};

export type WorkoutSessionRow = {
  id: string;
  student_id: string;
  workout_id: string | null;
  title: string;
  started_at: string;
  completed_at: string | null;
  notes: string | null;
  pain_flag: boolean;
  pain_note: string | null;
  import_id?: string | null;
  imported_by?: string | null;
  created_at: string;
  updated_at: string;
};

export type SessionSetRow = {
  id: string;
  session_id: string;
  exercise_id: string;
  set_number: number;
  load_kg: number;
  reps: number;
  rpe: number | null;
  notes: string | null;
  performed_at: string;
  created_at: string;
  updated_at: string;
};

export type Database = {
  public: {
    Tables: {
      profiles: {
        Row: ProfileRow;
        Insert: {
          id: string;
          role?: UserRole;
          full_name?: string;
          handle?: string | null;
          avatar_url?: string | null;
          created_at?: string;
          updated_at?: string;
        };
        Update: {
          full_name?: string;
          handle?: string | null;
          avatar_url?: string | null;
          updated_at?: string;
        };
        Relationships: [];
      };
      coach_students: {
        Row: CoachStudentRow;
        Insert: {
          id?: string;
          coach_id: string;
          student_id: string;
          status?: CoachStudentStatus;
          weekly_goal?: number;
          notes?: string | null;
          created_at?: string;
          updated_at?: string;
        };
        Update: {
          status?: CoachStudentStatus;
          weekly_goal?: number;
          notes?: string | null;
          updated_at?: string;
        };
        Relationships: [];
      };
      coach_invites: {
        Row: CoachInviteRow;
        Insert: {
          id?: string;
          coach_id: string;
          code: string;
          expires_at: string;
          max_uses?: number;
          uses_count?: number;
          created_at?: string;
        };
        Update: {
          expires_at?: string;
          max_uses?: number;
          uses_count?: number;
        };
        Relationships: [];
      };
      exercises: {
        Row: ExerciseRow;
        Insert: {
          id?: string;
          coach_id?: string | null;
          name: string;
          muscle_group: string;
          equipment?: string | null;
          notes?: string | null;
          created_at?: string;
          updated_at?: string;
        };
        Update: {
          name?: string;
          muscle_group?: string;
          equipment?: string | null;
          notes?: string | null;
          updated_at?: string;
        };
        Relationships: [];
      };
      workouts: {
        Row: WorkoutRow;
        Insert: {
          id?: string;
          coach_id: string;
          student_id?: string | null;
          title: string;
          coach_note?: string | null;
          estimated_minutes?: number | null;
          sort_order?: number;
          is_active?: boolean;
          created_at?: string;
          updated_at?: string;
        };
        Update: {
          student_id?: string | null;
          title?: string;
          coach_note?: string | null;
          estimated_minutes?: number | null;
          sort_order?: number;
          is_active?: boolean;
          updated_at?: string;
        };
        Relationships: [];
      };
      workout_exercises: {
        Row: WorkoutExerciseRow;
        Insert: {
          id?: string;
          workout_id: string;
          exercise_id: string;
          sort_order?: number;
          target_sets: number;
          target_reps: number;
          target_load_kg?: number | null;
          target_rpe?: number | null;
          rest_seconds?: number | null;
          notes?: string | null;
          created_at?: string;
          updated_at?: string;
        };
        Update: {
          sort_order?: number;
          target_sets?: number;
          target_reps?: number;
          target_load_kg?: number | null;
          target_rpe?: number | null;
          rest_seconds?: number | null;
          notes?: string | null;
          updated_at?: string;
        };
        Relationships: [];
      };
      workout_sessions: {
        Row: WorkoutSessionRow;
        Insert: {
          id?: string;
          student_id: string;
          workout_id?: string | null;
          title: string;
          started_at?: string;
          completed_at?: string | null;
          notes?: string | null;
          pain_flag?: boolean;
          pain_note?: string | null;
          import_id?: string | null;
          imported_by?: string | null;
          created_at?: string;
          updated_at?: string;
        };
        Update: {
          workout_id?: string | null;
          title?: string;
          started_at?: string;
          completed_at?: string | null;
          notes?: string | null;
          pain_flag?: boolean;
          pain_note?: string | null;
          updated_at?: string;
        };
        Relationships: [];
      };
      session_sets: {
        Row: SessionSetRow;
        Insert: {
          id?: string;
          session_id: string;
          exercise_id: string;
          set_number: number;
          load_kg: number;
          reps: number;
          rpe?: number | null;
          notes?: string | null;
          performed_at?: string;
          created_at?: string;
          updated_at?: string;
        };
        Update: {
          set_number?: number;
          load_kg?: number;
          reps?: number;
          rpe?: number | null;
          notes?: string | null;
          performed_at?: string;
          updated_at?: string;
        };
        Relationships: [];
      };
    };
    Views: Record<string, never>;
    Functions: {
      is_coach: {
        Args: Record<PropertyKey, never>;
        Returns: boolean;
      };
      is_coach_of: {
        Args: { p_student_id: string };
        Returns: boolean;
      };
      import_workout_history: {
        Args: { p_student_id: string; p_import_id: string; p_exercises: unknown; p_sessions: unknown };
        Returns: number;
      };
      redeem_coach_invite: {
        Args: { p_code: string };
        Returns: CoachStudentRow;
      };
    };
    Enums: Record<string, never>;
    CompositeTypes: Record<string, never>;
  };
};

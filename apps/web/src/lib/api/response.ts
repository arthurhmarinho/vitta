import { NextResponse } from "next/server";
import type { z } from "zod";

export type ApiSuccess<T> = {
  ok: true;
  data: T;
};

export type ApiFailure = {
  ok: false;
  error: {
    code: string;
    message: string;
    details?: unknown;
  };
};

export function ok<T>(data: T, status = 200): NextResponse<ApiSuccess<T>> {
  return NextResponse.json({ ok: true, data }, { status });
}

export function created<T>(data: T): NextResponse<ApiSuccess<T>> {
  return ok(data, 201);
}

export function apiError(
  status: number,
  code: string,
  message: string,
  details?: unknown
): NextResponse<ApiFailure> {
  const error: ApiFailure["error"] =
    details === undefined ? { code, message } : { code, message, details };

  return NextResponse.json({ ok: false, error }, { status });
}

export type ParseJsonResult<T> =
  | { ok: true; data: T }
  | { ok: false; response: NextResponse<ApiFailure> };

export async function parseJsonBody<TSchema extends z.ZodTypeAny>(
  request: Request,
  schema: TSchema
): Promise<ParseJsonResult<z.infer<TSchema>>> {
  let raw: unknown;

  try {
    raw = await request.json();
  } catch {
    return {
      ok: false,
      response: apiError(400, "INVALID_JSON", "Corpo da requisição JSON inválido."),
    };
  }

  const parsed = schema.safeParse(raw);

  if (!parsed.success) {
    return {
      ok: false,
      response: apiError(
        400,
        "VALIDATION_ERROR",
        "Dados inválidos.",
        parsed.error.flatten().fieldErrors
      ),
    };
  }

  return { ok: true, data: parsed.data };
}

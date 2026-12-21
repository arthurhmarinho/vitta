import { ok } from "@/lib/api/response";

export async function GET() {
  return ok({
    service: "vitta-api",
    version: "0.1.0",
    status: "healthy",
    timestamp: new Date().toISOString(),
  });
}

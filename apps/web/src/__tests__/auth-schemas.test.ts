import { describe, expect, it } from "vitest";
import { loginSchema, signupSchema, updateProfileSchema } from "@/lib/schemas/auth";

describe("auth schemas", () => {
  it("validates login input", () => {
    expect(
      loginSchema.safeParse({ email: "coach@vitta.app", password: "password123" }).success
    ).toBe(true);
    expect(loginSchema.safeParse({ email: "invalid", password: "123" }).success).toBe(false);
  });

  it("validates signup input with allowed roles", () => {
    expect(
      signupSchema.safeParse({
        fullName: "Marina Souza",
        email: "marina@vitta.app",
        password: "password123",
        role: "student",
      }).success
    ).toBe(true);

    expect(
      signupSchema.safeParse({
        fullName: "Marina Souza",
        email: "marina@vitta.app",
        password: "password123",
        role: "admin",
      }).success
    ).toBe(false);
  });

  it("validates updateProfileSchema rules", () => {
    expect(updateProfileSchema.safeParse({}).success).toBe(false);
    expect(updateProfileSchema.safeParse({ full_name: "Arthur" }).success).toBe(true);
    expect(updateProfileSchema.safeParse({ handle: "arthur_01" }).success).toBe(true);
    expect(updateProfileSchema.safeParse({ handle: null }).success).toBe(true);
    expect(updateProfileSchema.safeParse({ handle: "INVALID!" }).success).toBe(false);
    expect(
      updateProfileSchema.safeParse({
        avatar_url: "https://neezmrcznltmraphosrf.supabase.co/storage/v1/object/public/avatars/u/avatar.png",
      }).success
    ).toBe(true);
    expect(updateProfileSchema.safeParse({ avatar_url: null }).success).toBe(true);
    expect(
      updateProfileSchema.safeParse({
        avatar_url: "http://insecure.example.com/avatar.png",
      }).success
    ).toBe(false);
    expect(updateProfileSchema.safeParse({ role: "coach" }).success).toBe(false);
  });
});

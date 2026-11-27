import { describe, it, expect, beforeEach, afterEach } from "vitest";
import { getAdminAllowlist, isEmailInAllowlist, verifyAdminRequest } from "@/lib/auth/admin-auth";

describe("Admin Authorization & Allowlist Logic", () => {
  const originalEnv = process.env.ADMIN_EMAILS;

  beforeEach(() => {
    process.env.ADMIN_EMAILS = "admin@zenvora.app, developer@zenvora.app, Security-Lead@Zenvora.app";
  });

  afterEach(() => {
    process.env.ADMIN_EMAILS = originalEnv;
  });

  it("normalizes and parses comma-separated admin emails correctly", () => {
    const list = getAdminAllowlist();
    expect(list).toEqual(["admin@zenvora.app", "developer@zenvora.app", "security-lead@zenvora.app"]);
  });

  it("handles case-insensitive and trimmed email matching", () => {
    expect(isEmailInAllowlist("ADMIN@zenvora.app")).toBe(true);
    expect(isEmailInAllowlist("  developer@zenvora.app  ")).toBe(true);
    expect(isEmailInAllowlist("security-lead@zenvora.app")).toBe(true);
  });

  it("denies access to emails not present in the allowlist", () => {
    expect(isEmailInAllowlist("random_user@gmail.com")).toBe(false);
    expect(isEmailInAllowlist("hacker@malicious.com")).toBe(false);
    expect(isEmailInAllowlist(null)).toBe(false);
    expect(isEmailInAllowlist(undefined)).toBe(false);
  });

  it("denies all emails if allowlist is empty", () => {
    process.env.ADMIN_EMAILS = "";
    expect(isEmailInAllowlist("admin@zenvora.app")).toBe(false);
  });
});

describe("Server-Side Request Authorization Gate (verifyAdminRequest)", () => {
  beforeEach(() => {
    process.env.ADMIN_EMAILS = "admin@zenvora.app, dev@zenvora.app";
  });

  it("returns 401 Unauthorized when Authorization header is missing", async () => {
    const req = new Request("http://localhost:3000/api/system/status", {
      headers: {},
    });

    const result = await verifyAdminRequest(req);
    expect(result.authorized).toBe(false);
    expect(result.status).toBe(401);
    expect(result.error).toContain("Missing Authorization header");
  });

  it("returns 401 Unauthorized when Authorization header does not start with Bearer", async () => {
    const req = new Request("http://localhost:3000/api/system/status", {
      headers: {
        Authorization: "Basic dXNlcjpwYXNz",
      },
    });

    const result = await verifyAdminRequest(req);
    expect(result.authorized).toBe(false);
    expect(result.status).toBe(401);
  });

  it("returns 401 Unauthorized when Bearer token is empty", async () => {
    const req = new Request("http://localhost:3000/api/system/status", {
      headers: {
        Authorization: "Bearer   ",
      },
    });

    const result = await verifyAdminRequest(req);
    expect(result.authorized).toBe(false);
    expect(result.status).toBe(401);
    expect(result.error).toContain("Empty bearer token");
  });

  it("authorizes valid allowlisted user via mock dev token", async () => {
    const req = new Request("http://localhost:3000/api/system/status", {
      headers: {
        Authorization: "Bearer mock-admin-token:admin@zenvora.app",
      },
    });

    const result = await verifyAdminRequest(req);
    expect(result.authorized).toBe(true);
    expect(result.status).toBe(200);
    expect(result.user?.email).toBe("admin@zenvora.app");
    expect(result.user?.isAdmin).toBe(true);
  });

  it("returns 403 Forbidden when mock token has email not in allowlist", async () => {
    const req = new Request("http://localhost:3000/api/system/status", {
      headers: {
        Authorization: "Bearer mock-admin-token:unauthorized@gmail.com",
      },
    });

    const result = await verifyAdminRequest(req);
    expect(result.authorized).toBe(false);
    expect(result.status).toBe(403);
    expect(result.error).toContain("Forbidden: Email 'unauthorized@gmail.com' is not in the ADMIN_EMAILS allowlist");
  });

  it("rejects forged unsigned JWT payloads instead of trusting unverified claims", async () => {
    const header = Buffer.from(JSON.stringify({ alg: "none", typ: "JWT" })).toString("base64url");
    const payload = Buffer.from(
      JSON.stringify({
        aud: "zenvora-ai-document-manager",
        iss: "https://securetoken.google.com/zenvora-ai-document-manager",
        exp: Math.floor(Date.now() / 1000) + 3600,
        email: "admin@zenvora.app",
        sub: "forged-attacker",
      })
    ).toString("base64url");
    const forgedToken = `${header}.${payload}.forged-signature`;

    const req = new Request("http://localhost:3000/api/notifications/send", {
      headers: {
        Authorization: `Bearer ${forgedToken}`,
      },
    });

    const result = await verifyAdminRequest(req);
    expect(result.authorized).toBe(false);
    expect(result.status).toBe(401);
  });
});

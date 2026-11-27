import { describe, it, expect, beforeEach, afterEach } from "vitest";
import { NextRequest } from "next/server";
import { GET as getSystemStatus } from "@/app/api/system/status/route";
import { GET as getAnalytics } from "@/app/api/analytics/route";
import { GET as getCrashlytics } from "@/app/api/crashlytics/route";
import { GET as getPerformance } from "@/app/api/performance/route";
import { GET as getAdmob } from "@/app/api/admob/route";
import { POST as postCopilot } from "@/app/api/ai/copilot/route";
import { POST as postSendNotification } from "@/app/api/notifications/send/route";
import { GET as getNotificationHistory, DELETE as deleteNotificationHistory } from "@/app/api/notifications/history/route";
import { GET as getNotificationTemplates, POST as postNotificationTemplates } from "@/app/api/notifications/templates/route";

describe("Protected API Routes Verification", () => {
  const originalEnv = process.env.ADMIN_EMAILS;

  beforeEach(() => {
    process.env.ADMIN_EMAILS = "admin@zenvora.app";
  });

  afterEach(() => {
    process.env.ADMIN_EMAILS = originalEnv;
  });

  it("GET /api/system/status rejects unauthenticated requests with 401", async () => {
    const req = new NextRequest("http://localhost:3000/api/system/status");
    const res = await getSystemStatus(req);
    expect(res.status).toBe(401);

    const json = await res.json();
    expect(json.success).toBe(false);
  });

  it("GET /api/system/status rejects non-allowlisted accounts with 403", async () => {
    const req = new NextRequest("http://localhost:3000/api/system/status", {
      headers: {
        Authorization: "Bearer mock-admin-token:intruder@external.com",
      },
    });
    const res = await getSystemStatus(req);
    expect(res.status).toBe(403);

    const json = await res.json();
    expect(json.success).toBe(false);
    expect(json.error).toContain("Forbidden");
  });

  it("GET /api/system/status succeeds for authorized admin and returns service statuses", async () => {
    const req = new NextRequest("http://localhost:3000/api/system/status", {
      headers: {
        Authorization: "Bearer mock-admin-token:admin@zenvora.app",
      },
    });
    const res = await getSystemStatus(req);
    expect(res.status).toBe(200);

    const json = await res.json();
    expect(json.success).toBe(true);
    expect(json.data.projectId).toBe("zenvora-ai-document-manager");
    expect(json.data.services.length).toBe(5);

    // Ensure Crashlytics and Performance contain valid deep links
    const crashlytics = json.data.services.find((s: { id: string }) => s.id === "crashlytics");
    expect(crashlytics).toBeDefined();
    expect(crashlytics.deepLink).toContain("console.firebase.google.com");
  });

  it("GET /api/analytics returns mock preview when requested in dev environment", async () => {
    const req = new NextRequest("http://localhost:3000/api/analytics?mock=true", {
      headers: {
        Authorization: "Bearer mock-admin-token:admin@zenvora.app",
      },
    });
    const res = await getAnalytics(req);
    expect(res.status).toBe(200);

    const json = await res.json();
    expect(json.success).toBe(true);
    expect(json.data.status).toBe("mock_preview");
    expect(json.data.metrics.events.length).toBeGreaterThan(0);
  });

  it("GET /api/crashlytics returns verified deep links and instructions", async () => {
    const req = new NextRequest("http://localhost:3000/api/crashlytics", {
      headers: {
        Authorization: "Bearer mock-admin-token:admin@zenvora.app",
      },
    });
    const res = await getCrashlytics(req);
    expect(res.status).toBe(200);

    const json = await res.json();
    expect(json.success).toBe(true);
    expect(json.data.consoleUrl).toContain("console.firebase.google.com");
    expect(json.data.appPackage).toBe("com.zenvora.app");
  });

  it("GET /api/performance returns verified deep links and instructions", async () => {
    const req = new NextRequest("http://localhost:3000/api/performance", {
      headers: {
        Authorization: "Bearer mock-admin-token:admin@zenvora.app",
      },
    });
    const res = await getPerformance(req);
    expect(res.status).toBe(200);

    const json = await res.json();
    expect(json.success).toBe(true);
    expect(json.data.consoleUrl).toContain("console.firebase.google.com");
  });

  it("GET /api/admob provides clear separation between estimated and finalized revenue", async () => {
    const req = new NextRequest("http://localhost:3000/api/admob?mock=true", {
      headers: {
        Authorization: "Bearer mock-admin-token:admin@zenvora.app",
      },
    });
    const res = await getAdmob(req);
    expect(res.status).toBe(200);

    const json = await res.json();
    expect(json.success).toBe(true);
    expect(json.data.metrics.estimatedEarningsToday).toBeDefined();
    expect(json.data.metrics.finalizedEarningsLastMonth).toBeDefined();
  });

  it("rejects unauthenticated requests to notifications and copilot admin endpoints with 401", async () => {
    const reqPostNotif = new NextRequest("http://localhost:3000/api/notifications/send", {
      method: "POST",
      body: JSON.stringify({ targetType: "all", title: "Test", body: "Test" }),
    });
    expect((await postSendNotification(reqPostNotif)).status).toBe(401);

    const reqCopilot = new NextRequest("http://localhost:3000/api/ai/copilot", {
      method: "POST",
      body: JSON.stringify({ prompt: "hi" }),
    });
    expect((await postCopilot(reqCopilot)).status).toBe(401);

    const reqHistory = new NextRequest("http://localhost:3000/api/notifications/history");
    expect((await getNotificationHistory(reqHistory)).status).toBe(401);
    expect((await deleteNotificationHistory(new NextRequest("http://localhost:3000/api/notifications/history?id=1"))).status).toBe(401);

    const reqTemplates = new NextRequest("http://localhost:3000/api/notifications/templates");
    expect((await getNotificationTemplates(reqTemplates)).status).toBe(401);
    expect((await postNotificationTemplates(new NextRequest("http://localhost:3000/api/notifications/templates", {
      method: "POST",
      body: JSON.stringify({ name: "t", title: "t", body: "b" }),
    }))).status).toBe(401);
  });
});

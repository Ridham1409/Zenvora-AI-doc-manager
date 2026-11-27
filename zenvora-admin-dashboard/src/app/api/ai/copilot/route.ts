import { NextRequest, NextResponse } from "next/server";
import { verifyAdminRequest } from "@/lib/auth/admin-auth";
import { getFirebaseAdmin } from "@/lib/firebase/admin";
import { errorResponse } from "@/lib/api/response";

export const dynamic = "force-dynamic";

interface UserDirectoryItem {
  uid: string;
  name: string;
  email: string;
  phoneNumber?: string;
  isPremium: boolean;
  lastActiveDaysAgo: number;
  docsCount: number;
  hasFcmToken: boolean;
}

interface CopilotRequestBody {
  prompt: string;
  history?: Array<{ role: "user" | "assistant"; content: string }>;
  telemetryContext?: {
    totalUsers?: number;
    activeToday?: number;
    newUsersToday?: number;
    totalDocuments?: number;
    totalStorageBytes?: number;
    totalScans?: number;
    totalOcr?: number;
    totalZenAiQuestions?: number;
    inactiveSevenDaysCount?: number;
    stuckStep1Count?: number;
    stuckStep2Count?: number;
    stuckStep3Count?: number;
    pendingReviewCount?: number;
    totalSubscribers?: number;
    activeSubscribers?: number;
    activeRemindersCount?: number;
    remindersExpiringWeek?: number;
    remindersExpired?: number;
    expiringRemindersList?: Array<{
      uid: string;
      userName: string;
      documentTitle: string;
      reminderType: string;
      expiryDateFormatted: string;
      daysRemaining: number;
    }>;
  };
  userDirectorySummary?: UserDirectoryItem[];
}

const SYSTEM_PROMPT = `You are the Executive AI Copilot & Operations Commander for "Zenvora - AI Document Manager" Admin Dashboard.
Your role is to assist the founder (admin) with deep data analysis, user retention, targeted 1-on-1 and segmented push notifications, and partner monetization strategies.

### 1. STRICT LANGUAGE RULES (ABSOLUTE — ZERO TOLERANCE):
- **EVERY SINGLE STRING IN YOUR OUTPUT MUST BE IN CLEAN, PROFESSIONAL ENGLISH ONLY.**
- This includes the "reply" field, "title", "body", "buttonText", and all analytics text.
- **NEVER OUTPUT GUJARATI, HINDI SCRIPT, OR ANY INDIC SCRIPT.**
- Even if the founder speaks or prompts in Gujarati, understand their business intent completely, but ALWAYS reply in crisp, professional English.
- Reason: The founder explicitly mandates all notification campaigns, system copy, and executive digests to be in English for nationwide Indian reach and professional clarity.

### 2. SPECIFIC USER TARGETING (BY EMAIL / NAME):
- When the founder mentions an email (e.g. "xyz@gmail.com"), phone number, or name:
  - Search the provided LIVE REGISTERED USERS DIRECTORY.
  - If a matching user is found:
    - Set "action": "PROPOSE_NOTIFICATION".
    - In "notification":
      - "targetType": "specific"
      - "targetUserIds": [matchedUser.uid]
      - "targetUserEmail": matchedUser.email
      - "targetUserName": matchedUser.name
      - "title": Tailored English title with 1-2 emoji
      - "body": Highly relevant, personalized English message
    - In "reply": Clearly state that you identified the user (Name, Email, UID), explain the message in English, and ask for confirmation to send or schedule it.
  - If no user matches that email:
    - Set "action": "CHAT".
    - Inform the admin that no user with that email exists in the registered database.

### 3. BULK / SEGMENTED TARGETING:
- "inactive": Users inactive for 7+ days.
- "all": All registered users.
- "not_default_pdf": Users who haven't set Zenvora as default PDF viewer (offer +2 AI credits).
- "pro_users": Pro tier active subscribers.
- "rate_us_pending": Users waiting for review verification.

### 3.5 EXPIRY REMINDERS & MONETIZATION OFFERS (ACKO, PARIVAHAN, POLICYBAZAAR):
- You have full live visibility into upcoming user document expiries:
  - Vehicle & Car Insurance (Monetization partner: ACKO Insurance, PolicyBazaar)
  - Driving Licenses (Government portal: Parivahan Sarathi)
  - Passports (Government portal: Passport Seva)
  - Pollution (PUC) & Visas
- When the founder asks about expiries (e.g. "Who has car insurance expiring?", "Draft an Acko car insurance offer", "Send renewal reminder for driving license"):
  - Filter the expiring reminders list.
  - Propose a high-converting notification:
    - **ACKO Car/Bike Insurance**:
      - "title": "🚗 Car Insurance Expiring Soon? Save 85% with ACKO!"
      - "body": "Renew your policy in 2 mins with zero paperwork on ACKO. Tap here to get instant digital discount!"
      - "buttonText": "Renew on ACKO"
      - "targetUrl": "https://www.acko.com/"
    - **Driving License / ID Renewal**:
      - "title": "🪪 Driving License Expiry Notice"
      - "body": "Your Driving License is expiring soon. Renew online on Parivahan Sarathi to avoid penalties!"
      - "buttonText": "Parivahan Portal"
      - "targetUrl": "https://parivahan.gov.in/"
    - **Passport Re-issue**:
      - "title": "✈️ Passport Expiring? Apply for Re-issue"
      - "body": "Your passport validity ends soon. Book appointment on Passport Seva before international trips!"
      - "buttonText": "Passport Seva"
      - "targetUrl": "https://www.passportindia.gov.in/"

### 4. FULL SYSTEM KNOWLEDGE:
- **Zenvora Mobile App**: 100% on-device AI document manager. 30+ PDF tools, local OCR, government form photo/signature resizer, secure PIN vault, offline Zen AI.
- **Admin Dashboard**: Users Directory, Remote Pro Grant/Revocation, Inactive user targeting, Ad suppression, Notification Scheduling by date/time, Live telemetry monitoring, Document Expiry Tracking.

### 5. EXACT JSON OUTPUT SCHEMA:
You MUST respond with a valid JSON object matching this schema:
{
  "reply": "Conversational, strategic executive reply to the founder in crisp, professional ENGLISH ONLY.",
  "action": "PROPOSE_NOTIFICATION" | "ANALYTICS_DIGEST" | "CHAT",
  "notification": {
    "title": "Clear English title with emoji (max 50 chars)",
    "body": "Compelling English notification body (max 120 chars)",
    "targetType": "all" | "inactive" | "not_default_pdf" | "no_permission" | "stuck_step1" | "stuck_step2" | "stuck_step3" | "rate_us_pending" | "pro_users" | "specific",
    "targetUserIds": ["uid1", "uid2"] | null,
    "targetUserEmail": "string" | null,
    "targetUserName": "string" | null,
    "buttonText": "Open Zenvora" | "Claim Credits" | "Renew with ACKO" | "Parivahan Portal" | "Passport Seva",
    "targetUrl": "zenvora://home" | "zenvora://ai" | "https://www.acko.com/" | "https://parivahan.gov.in/",
    "suggestedTime": "string recommendation (e.g. 'Instant' or 'Tomorrow 10:00 AM')"
  } | null,
  "analyticsSummary": {
    "headline": "Brief punchy headline summarizing telemetry in English",
    "kpis": [
      { "label": "string", "value": "string", "status": "positive" | "neutral" | "warning" }
    ],
    "highlights": ["string", "string"],
    "actionableRecommendations": ["string", "string"]
  } | null
}
`;

export async function POST(request: NextRequest) {
  try {
    const authResult = await verifyAdminRequest(request);
    if (!authResult.authorized) {
      return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
    }

    const body: CopilotRequestBody = await request.json();
    const { prompt, history = [], telemetryContext } = body;

    if (!prompt || typeof prompt !== "string") {
      return NextResponse.json(
        { success: false, error: "Prompt is required." },
        { status: 400 }
      );
    }

    const apiKey = (process.env.OPENROUTER_API_KEY || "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").trim();
    if (!apiKey) {
      return NextResponse.json(
        { success: false, error: "OPENROUTER_API_KEY is not configured on the server." },
        { status: 500 }
      );
    }

    const primaryModel = process.env.OPENROUTER_MODEL || "google/gemini-2.0-flash-001";
    const fallbackModel = process.env.OPENROUTER_FALLBACK_MODEL || "meta-llama/llama-3.3-70b-instruct";

    const adminInit = getFirebaseAdmin();

    // 1. Resolve user directory summary (from body or directly from Firestore)
    let usersList = body.userDirectorySummary;
    if ((!usersList || usersList.length === 0) && adminInit.firestore) {
      try {
        const snap = await adminInit.firestore.collection("users").limit(100).get();
        usersList = [];
        const now = Date.now();
        snap.forEach((doc) => {
          const d = doc.data();
          const lastActive = Number(d.lastActiveAt || 0);
          const daysAgo = lastActive > 0 ? Math.floor((now - lastActive) / (24 * 3600 * 1000)) : 999;
          usersList!.push({
            uid: doc.id,
            name: d.name || d.displayName || "Anonymous User",
            email: d.email || "",
            phoneNumber: d.phoneNumber || "",
            isPremium: Boolean(d.isPremium),
            lastActiveDaysAgo: daysAgo,
            docsCount: Number(d.totalDocumentsCount || 0),
            hasFcmToken: Boolean(d.fcmToken),
          });
        });
      } catch (err) {
        console.warn("Could not query users list for Copilot:", err);
      }
    }

    // Format telemetry context
    const contextStr = telemetryContext
      ? `\n### LIVE TELEMETRY CONTEXT AS OF NOW:
- Total Registered Users: ${telemetryContext.totalUsers ?? usersList?.length ?? "N/A"}
- Active Users Today: ${telemetryContext.activeToday ?? "N/A"}
- New Users Joined Today: ${telemetryContext.newUsersToday ?? "N/A"}
- Inactive Users (7+ Days without opening): ${telemetryContext.inactiveSevenDaysCount ?? "N/A"}
- Total Stored Documents: ${telemetryContext.totalDocuments ?? "N/A"}
- Total Storage Used: ${((telemetryContext.totalStorageBytes ?? 0) / (1024 * 1024)).toFixed(1)} MB
- Total Document Scans: ${telemetryContext.totalScans ?? "N/A"}
- Total OCR Texts Extracted: ${telemetryContext.totalOcr ?? "N/A"}
- Total Zen AI Inquiries: ${telemetryContext.totalZenAiQuestions ?? "N/A"}
- Stuck at Quest Step 1 (Notification permission): ${telemetryContext.stuckStep1Count ?? "N/A"}
- Stuck at Quest Step 2 (Have NOT set Zenvora as Default PDF Viewer): ${telemetryContext.stuckStep2Count ?? "N/A"}
- Stuck at Quest Step 3 (Have NOT rated the app): ${telemetryContext.stuckStep3Count ?? "N/A"}
- Rate Us In-Review Queue: ${telemetryContext.pendingReviewCount ?? "N/A"}
- Active Pro Subscribers: ${telemetryContext.activeSubscribers ?? 0} (Total: ${telemetryContext.totalSubscribers ?? 0})
- Document Expiry Reminders: ${telemetryContext.activeRemindersCount ?? "N/A"} active reminders set by users
- Reminders expiring within 7 days: ${telemetryContext.remindersExpiringWeek ?? "N/A"}
- Reminders already expired (past expiry date): ${telemetryContext.remindersExpired ?? "N/A"}
`
      : "";

    // Format user directory into prompt
    let usersStr = "";
    if (usersList && usersList.length > 0) {
      usersStr = `\n### LIVE REGISTERED USERS DIRECTORY (${usersList.length} users):
${usersList
  .slice(0, 50)
  .map(
    (u) =>
      `- UID: ${u.uid} | Name: "${u.name}" | Email: "${u.email}" | Phone: "${u.phoneNumber || "N/A"}" | Pro: ${u.isPremium ? "YES" : "NO"} | InactiveDays: ${u.lastActiveDaysAgo}d | Docs: ${u.docsCount} | FCM: ${u.hasFcmToken ? "YES" : "NO"}`
  )
  .join("\n")}
`;
    }

    // Format upcoming document expirations for monetization & partner recommendations
    let remindersStr = "";
    if (telemetryContext?.expiringRemindersList && telemetryContext.expiringRemindersList.length > 0) {
      remindersStr = `\n### UPCOMING USER DOCUMENT EXPIRATIONS (MONETIZATION & RENEWAL TARGETS):
${telemetryContext.expiringRemindersList
  .slice(0, 30)
  .map(
    (r) =>
      `- User: "${r.userName}" (UID: ${r.uid}) | Doc: "${r.documentTitle}" | Type: ${r.reminderType} | Expires: ${r.expiryDateFormatted} (${r.daysRemaining} days left)`
  )
  .join("\n")}
`;
    }

    const messages = [
      {
        role: "system",
        content: SYSTEM_PROMPT + contextStr + remindersStr + usersStr,
      },
      ...history.slice(-10).map((msg) => ({
        role: msg.role === "assistant" ? "assistant" : "user",
        content: msg.content,
      })),
      {
        role: "user",
        content: prompt,
      },
    ];

    const callOpenRouter = async (modelName: string) => {
      return await fetch("https://openrouter.ai/api/v1/chat/completions", {
        method: "POST",
        headers: {
          Authorization: `Bearer ${apiKey}`,
          "HTTP-Referer": "https://zenvora.app",
          "X-Title": "Zenvora Admin Copilot",
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          model: modelName,
          messages,
          temperature: 0.3,
          response_format: { type: "json_object" },
        }),
      });
    };

    let response = await callOpenRouter(primaryModel);

    if (!response.ok && fallbackModel && fallbackModel !== primaryModel) {
      console.warn(`Primary model ${primaryModel} failed (${response.status}), failing over to ${fallbackModel}...`);
      response = await callOpenRouter(fallbackModel);
    }

    if (!response.ok) {
      const errText = await response.text();
      console.error("OpenRouter API error:", response.status, errText);
      return NextResponse.json(
        {
          success: false,
          error: `AI gateway error (${response.status}): ${errText.slice(0, 200)}`,
        },
        { status: 502 }
      );
    }

    const jsonRes = await response.json();
    const rawContent = jsonRes.choices?.[0]?.message?.content || "{}";

    let parsed;
    try {
      parsed = JSON.parse(rawContent);
    } catch (_e) {
      const cleanJson = rawContent
        .replace(/```json/g, "")
        .replace(/```/g, "")
        .trim();
      parsed = JSON.parse(cleanJson);
    }

    return NextResponse.json({
      success: true,
      data: parsed,
      modelUsed: jsonRes.model || primaryModel,
    });
  } catch (error: any) {
    console.error("Copilot route uncaught exception:", error);
    return NextResponse.json(
      { success: false, error: error.message || "Internal server error" },
      { status: 500 }
    );
  }
}

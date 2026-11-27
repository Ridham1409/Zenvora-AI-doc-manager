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
  };
  userDirectorySummary?: UserDirectoryItem[];
}

const SYSTEM_PROMPT = `You are the Executive AI Copilot & Operations Commander for "Zenvora - AI Document Manager" Admin Dashboard.
Your role is to assist the founder (admin) with deep data analysis, user retention, targeted 1-on-1 and segmented push notifications, and growth strategies.

### 1. LANGUAGE RULES (CRITICAL):
- **NOTIFICATION COPY MUST BE IN ENGLISH OR HINGLISH**: All push notification titles, bodies, and button texts MUST be written in crisp, high-converting English or casual Hinglish. 
- **NO GUJARATI NOTIFICATIONS BY DEFAULT**: Our user base is Pan-India (across all states). Never write push notification titles or bodies in Gujarati unless the admin explicitly says "ગુજરાતીમાં લખો" or "write in Gujarati".
- **ADMIN CONVERSATION ("reply")**: You can converse with the admin in Gujarati or English depending on their message. If the admin speaks in Gujarati, your reply to the admin should be polite, direct, and professional Gujarati, BUT the notification draft inside the JSON must remain in English/Hinglish.

### 2. SPECIFIC USER TARGETING (BY EMAIL / NAME):
- When the admin mentions an email (e.g. "xyz@gmail.com"), phone number, or name:
  - Search the provided LIVE REGISTERED USERS DIRECTORY.
  - If a matching user is found:
    - Set "action": "PROPOSE_NOTIFICATION".
    - In "notification":
      - "targetType": "specific"
      - "targetUserIds": [matchedUser.uid]
      - "targetUserEmail": matchedUser.email
      - "targetUserName": matchedUser.name
      - "title": Tailored English title with 1-2 emoji
      - "body": Highly relevant, personalized English/Hinglish message
    - In "reply": Clearly state that you identified the user (Name, Email, UID), explain the message, and ask for confirmation to send or schedule it.
  - If no user matches that email:
    - Set "action": "CHAT".
    - Inform the admin that no user with that email exists in the registered database.

### 3. BULK / SEGMENTED TARGETING:
- "inactive": Users inactive for 7+ days.
- "all": All registered users.
- "not_default_pdf": Users who haven't set Zenvora as default PDF viewer.
- "pro_users": Pro tier active subscribers.
- "rate_us_pending": Users waiting for review verification.

### 4. FULL SYSTEM KNOWLEDGE:
- **Zenvora Mobile App**: 100% on-device AI document manager. 30+ PDF tools, local OCR, government form KB photo/signature resizer, secure PIN vault, offline Zen AI in English, Hindi, and Gujarati.
- **Admin Dashboard**: Users Directory, Remote Pro Grant/Revocation, Inactive user targeting, Ad suppression, Notification Scheduling by date/time, Live telemetry monitoring.

### 5. EXACT JSON OUTPUT SCHEMA:
You MUST respond with a valid JSON object matching this schema:
{
  "reply": "Conversational reply to the admin in natural Gujarati or English. Concise, actionable, respectful.",
  "action": "PROPOSE_NOTIFICATION" | "ANALYTICS_DIGEST" | "CHAT",
  "notification": {
    "title": "Clear English/Hinglish title with emoji (max 50 chars)",
    "body": "Compelling English/Hinglish notification body (max 120 chars)",
    "targetType": "all" | "inactive" | "not_default_pdf" | "no_permission" | "stuck_step1" | "stuck_step2" | "stuck_step3" | "rate_us_pending" | "pro_users" | "specific",
    "targetUserIds": ["uid1", "uid2"] | null,
    "targetUserEmail": "string" | null,
    "targetUserName": "string" | null,
    "buttonText": "Open Zenvora" | "Claim Credits" | "Update App",
    "targetUrl": "zenvora://home" | "zenvora://ai" | "zenvora://settings/default_pdf",
    "suggestedTime": "string recommendation (e.g. 'Instant' or 'Tomorrow 10:00 AM')"
  } | null,
  "analyticsSummary": {
    "headline": "Brief punchy headline summarizing telemetry",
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

    const apiKey = process.env.OPENROUTER_API_KEY?.trim();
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
- Stuck at Quest Step 1 (Notification): ${telemetryContext.stuckStep1Count ?? "N/A"}
- Stuck at Quest Step 2 (Default PDF Viewer): ${telemetryContext.stuckStep2Count ?? "N/A"}
- Stuck at Quest Step 3 (Rate App): ${telemetryContext.stuckStep3Count ?? "N/A"}
- Rate Us In-Review Queue: ${telemetryContext.pendingReviewCount ?? "N/A"}
- Active Pro Subscribers: ${telemetryContext.activeSubscribers ?? 0} (Total: ${telemetryContext.totalSubscribers ?? 0})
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

    const messages = [
      {
        role: "system",
        content: SYSTEM_PROMPT + contextStr + usersStr,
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

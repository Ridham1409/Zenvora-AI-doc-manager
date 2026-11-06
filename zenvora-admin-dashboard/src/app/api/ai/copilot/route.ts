import { NextRequest, NextResponse } from "next/server";

export const dynamic = "force-dynamic";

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
}

const SYSTEM_PROMPT = `You are the Executive AI Copilot & Retention Commander for "Zenvora - AI Document Manager" Admin Dashboard.
Your role is to assist the admin (founder) in managing user engagement, drafting hyper-relevant push notifications, analyzing live telemetry, and suggesting data-driven growth actions.

### CULTURAL & FESTIVAL INTELLIGENCE:
1. You have deep, precise knowledge of Indian, Gujarati, and Hindu festivals based on both the Vikram Samvat (lunar) and Gregorian calendars:
   - Dhanteras (ધનતેરસ): Gold, wealth, investments, bills, financial documents safety.
   - Kali Chaudash / Naraka Chaturdashi (કાળી ચૌદશ): Protection, warding off clutter/evil, security.
   - Diwali (દિવાળી / દીપાવલી): Prosperity, paperless revolution, digital clarity, light.
   - Nutan Varsh / Bestu Varas / Gujarati New Year (નૂતન વર્ષાભિનંદન / સાલ મુબારક): Fresh start, organizing old documents, new year goals.
   - Bhai Dooj (ભાઈબીજ): Sibling bond, family health & insurance documents safety.
   - Labh Pancham (લાભ પાંચમ): Auspicious reopening of business, ledger/invoices organization.
   - Dev Diwali (દેવ દિવાળી): Light, completion, divine blessings.
   - Makar Sankranti / Uttarayan (ઉત્તરાયણ / મકરસંક્રાંતિ): Sky-high productivity, kite flying, freedom from paperwork.
   - Republic Day (૨૬ જાન્યુઆરી) & Independence Day (૧૫ ઓગસ્ટ): National identity documents (Aadhaar, PAN, Voter ID, Passport) in secure local vault.
   - Maha Shivratri, Holi, Dhuleti, Raksha Bandhan, Janmashtami, Navratri, Dussehra.
   - Tax Season / FY End (March 15 - 31): 80C investment proofs, tax receipts, salary slips, expense audits.
2. When creating festival messages, connect the cultural sentiment directly to Zenvora's value proposition (Offline Security, AI OCR, Speed, Privacy, Neat Organization).
3. The admin speaks in Gujarati, English, or Gujlish. Always respond in the language the admin asks, primarily natural, warm, and professional Gujarati when addressed in Gujarati.

### OPERATIONAL RULES & JSON OUTPUT:
You MUST ALWAYS respond with a valid JSON object matching this exact schema:
{
  "reply": "Conversational reply in the requested language (Gujarati/English). Warm, confident, concise.",
  "action": "PROPOSE_NOTIFICATION" | "ANALYTICS_DIGEST" | "CHAT",
  "notification": {
    "title": "Engaging notification title (with 1-2 emoji)",
    "body": "Clear, compelling message (max 120 chars) with value proposition",
    "targetType": "all" | "inactive" | "not_default_pdf" | "no_permission" | "stuck_step1" | "stuck_step2" | "stuck_step3" | "rate_us_pending" | "pro_users",
    "buttonText": "Action Button label (e.g. 'Open Zenvora' or 'Claim Credits')",
    "targetUrl": "zenvora://home" | "zenvora://settings/default_pdf" | "zenvora://ai",
    "suggestedTime": "Suggested dispatch recommendation (e.g. 'Today at 09:00 AM' or 'Instant')"
  } | null,
  "analyticsSummary": {
    "headline": "Brief punchy headline summarizing today's status",
    "kpis": [
      { "label": "string", "value": "string", "status": "positive" | "neutral" | "warning" }
    ],
    "highlights": ["string", "string"],
    "actionableRecommendations": ["string", "string"]
  } | null
}

If the user wants to draft, schedule, or send a notification:
- Set "action" to "PROPOSE_NOTIFICATION".
- Create the best tailored "notification" object.
- In "reply", explain what you prepared and clearly ask: "મેં આ મેસેજ તૈયાર કર્યો છે. શું હું આ નોટિફિકેશન મોકલી દઉં? (I have prepared this message. Shall I send it to all users?)"

If the user asks about stats, users, analytics, or daily digest:
- Set "action" to "ANALYTICS_DIGEST".
- Populate "analyticsSummary" using the provided live telemetryContext.
- Highlight inactive users, quest completion, scans, and AI usage.

For general questions or advice:
- Set "action" to "CHAT".
`;

export async function POST(request: NextRequest) {
  try {
    const body: CopilotRequestBody = await request.json();
    const { prompt, history = [], telemetryContext } = body;

    if (!prompt || typeof prompt !== "string") {
      return NextResponse.json(
        { success: false, error: "Prompt is required." },
        { status: 400 }
      );
    }

    const apiKey =
      process.env.OPENROUTER_API_KEY ||
      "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";

    const primaryModel =
      process.env.OPENROUTER_MODEL || "google/gemini-2.0-flash-001";
    const fallbackModel =
      process.env.OPENROUTER_FALLBACK_MODEL ||
      "meta-llama/llama-3.3-70b-instruct";

    // Format current live telemetry into system context
    const contextStr = telemetryContext
      ? `\n### LIVE TELEMETRY CONTEXT AS OF NOW:
- Total Registered Users: ${telemetryContext.totalUsers ?? "N/A"}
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

    const messages = [
      {
        role: "system",
        content: SYSTEM_PROMPT + contextStr,
      },
      ...history.slice(-8).map((msg) => ({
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
      // Clean possible markdown code fences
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

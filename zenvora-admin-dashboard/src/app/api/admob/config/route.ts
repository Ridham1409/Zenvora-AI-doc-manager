import { NextRequest, NextResponse } from "next/server";
import { getFirebaseAdmin } from "@/lib/firebase/admin";
import { verifyAdminRequest } from "@/lib/auth/admin-auth";
import { errorResponse } from "@/lib/api/response";

export const dynamic = "force-dynamic";

export type AdMode =
  | "all"
  | "disabled"
  | "banner_only"
  | "video_only"
  | "app_open_only"
  | "custom";

export interface GlobalAdControlConfig {
  adsEnabled: boolean;
  adMode: AdMode;
  bannerEnabled: boolean;
  interstitialEnabled: boolean;
  rewardedEnabled: boolean;
  appOpenEnabled: boolean;
  nativeEnabled: boolean;
  folderExitAdsEnabled: boolean;
  checklistItemAdsEnabled: boolean;
  folderCreateAdsEnabled: boolean;
  documentImportAdsEnabled: boolean;
  updatedAt: number;
  updatedBy?: string;
}

const DEFAULT_AD_CONFIG: GlobalAdControlConfig = {
  adsEnabled: true,
  adMode: "all",
  bannerEnabled: true,
  interstitialEnabled: true,
  rewardedEnabled: true,
  appOpenEnabled: true,
  nativeEnabled: true,
  folderExitAdsEnabled: false,
  checklistItemAdsEnabled: false,
  folderCreateAdsEnabled: true,
  documentImportAdsEnabled: true,
  updatedAt: 0,
};

function resolveFlagsForMode(mode: AdMode, body: Partial<GlobalAdControlConfig>): GlobalAdControlConfig {
  const now = Date.now();
  switch (mode) {
    case "disabled":
      return {
        adsEnabled: false,
        adMode: "disabled",
        bannerEnabled: false,
        interstitialEnabled: false,
        rewardedEnabled: false,
        appOpenEnabled: false,
        nativeEnabled: false,
        folderExitAdsEnabled: false,
        checklistItemAdsEnabled: false,
        folderCreateAdsEnabled: false,
        documentImportAdsEnabled: false,
        updatedAt: now,
      };
    case "all":
      return {
        adsEnabled: true,
        adMode: "all",
        bannerEnabled: true,
        interstitialEnabled: true,
        rewardedEnabled: true,
        appOpenEnabled: true,
        nativeEnabled: true,
        folderExitAdsEnabled: false, // Default false to avoid user friction
        checklistItemAdsEnabled: false, // Default false to avoid user friction
        folderCreateAdsEnabled: true,
        documentImportAdsEnabled: true,
        updatedAt: now,
      };
    case "banner_only":
      return {
        adsEnabled: true,
        adMode: "banner_only",
        bannerEnabled: true,
        interstitialEnabled: false,
        rewardedEnabled: false,
        appOpenEnabled: false,
        nativeEnabled: false,
        folderExitAdsEnabled: false,
        checklistItemAdsEnabled: false,
        folderCreateAdsEnabled: false,
        documentImportAdsEnabled: false,
        updatedAt: now,
      };
    case "video_only":
      return {
        adsEnabled: true,
        adMode: "video_only",
        bannerEnabled: false,
        interstitialEnabled: true,
        rewardedEnabled: true,
        appOpenEnabled: false,
        nativeEnabled: false,
        folderExitAdsEnabled: false,
        checklistItemAdsEnabled: false,
        folderCreateAdsEnabled: true,
        documentImportAdsEnabled: true,
        updatedAt: now,
      };
    case "app_open_only":
      return {
        adsEnabled: true,
        adMode: "app_open_only",
        bannerEnabled: false,
        interstitialEnabled: false,
        rewardedEnabled: false,
        appOpenEnabled: true,
        nativeEnabled: false,
        folderExitAdsEnabled: false,
        checklistItemAdsEnabled: false,
        folderCreateAdsEnabled: false,
        documentImportAdsEnabled: false,
        updatedAt: now,
      };
    case "custom":
    default: {
      const adsEnabled = body.adsEnabled ?? true;
      return {
        adsEnabled,
        adMode: "custom",
        bannerEnabled: adsEnabled && Boolean(body.bannerEnabled ?? true),
        interstitialEnabled: adsEnabled && Boolean(body.interstitialEnabled ?? true),
        rewardedEnabled: adsEnabled && Boolean(body.rewardedEnabled ?? true),
        appOpenEnabled: adsEnabled && Boolean(body.appOpenEnabled ?? true),
        nativeEnabled: adsEnabled && Boolean(body.nativeEnabled ?? true),
        folderExitAdsEnabled: adsEnabled && Boolean(body.folderExitAdsEnabled ?? false),
        checklistItemAdsEnabled: adsEnabled && Boolean(body.checklistItemAdsEnabled ?? false),
        folderCreateAdsEnabled: adsEnabled && Boolean(body.folderCreateAdsEnabled ?? true),
        documentImportAdsEnabled: adsEnabled && Boolean(body.documentImportAdsEnabled ?? true),
        updatedAt: now,
      };
    }
  }
}

export async function GET(request: NextRequest) {
  try {
    const authResult = await verifyAdminRequest(request);
    if (!authResult.authorized) {
      return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
    }

    const { firestore, isConfigured } = getFirebaseAdmin();
    if (!isConfigured || !firestore) {
      return NextResponse.json({
        success: true,
        config: DEFAULT_AD_CONFIG,
        configured: false,
      });
    }

    const snap = await firestore.collection("system_status").doc("ad_controls").get();
    if (!snap.exists) {
      return NextResponse.json({
        success: true,
        config: DEFAULT_AD_CONFIG,
        configured: true,
      });
    }

    const data = snap.data() || {};
    const config: GlobalAdControlConfig = {
      adsEnabled: data.adsEnabled ?? true,
      adMode: (data.adMode as AdMode) || (data.adsEnabled === false ? "disabled" : "all"),
      bannerEnabled: data.bannerEnabled ?? true,
      interstitialEnabled: data.interstitialEnabled ?? true,
      rewardedEnabled: data.rewardedEnabled ?? true,
      appOpenEnabled: data.appOpenEnabled ?? true,
      nativeEnabled: data.nativeEnabled ?? true,
      folderExitAdsEnabled: data.folderExitAdsEnabled ?? false,
      checklistItemAdsEnabled: data.checklistItemAdsEnabled ?? false,
      folderCreateAdsEnabled: data.folderCreateAdsEnabled ?? true,
      documentImportAdsEnabled: data.documentImportAdsEnabled ?? true,
      updatedAt: data.updatedAt ?? 0,
      updatedBy: data.updatedBy,
    };

    return NextResponse.json({
      success: true,
      config,
      configured: true,
    });
  } catch (error: unknown) {
    return NextResponse.json(
      { success: false, error: error instanceof Error ? error.message : "Failed to load ad config" },
      { status: 500 }
    );
  }
}

export async function POST(request: NextRequest) {
  try {
    const authResult = await verifyAdminRequest(request);
    if (!authResult.authorized) {
      return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
    }

    const { firestore, isConfigured } = getFirebaseAdmin();
    if (!isConfigured || !firestore) {
      return errorResponse("Firebase Admin is not configured on the server", 500);
    }

    const body = (await request.json()) as Partial<GlobalAdControlConfig>;
    const mode: AdMode = body.adMode || (body.adsEnabled === false ? "disabled" : "custom");
    const nextConfig = resolveFlagsForMode(mode, body);
    nextConfig.updatedBy = authResult.user?.email || authResult.user?.uid || "admin";

    await firestore
      .collection("system_status")
      .doc("ad_controls")
      .set(nextConfig, { merge: true });

    return NextResponse.json({
      success: true,
      config: nextConfig,
    });
  } catch (error: unknown) {
    return NextResponse.json(
      { success: false, error: error instanceof Error ? error.message : "Failed to save ad config" },
      { status: 500 }
    );
  }
}

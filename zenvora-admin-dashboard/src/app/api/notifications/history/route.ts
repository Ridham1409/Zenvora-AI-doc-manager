import { NextRequest, NextResponse } from "next/server";
import { getFirebaseAdmin } from "@/lib/firebase/admin";
import { verifyAdminRequest } from "@/lib/auth/admin-auth";
import { errorResponse } from "@/lib/api/response";

export const dynamic = "force-dynamic";

export async function GET(request: NextRequest) {
  try {
    const authResult = await verifyAdminRequest(request);
    if (!authResult.authorized) {
      return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
    }

    const adminInit = getFirebaseAdmin();
    const { firestore, isConfigured } = adminInit;

    if (!isConfigured || !firestore) {
      return NextResponse.json({
        success: true,
        broadcasts: [],
        message: "Firebase Admin is not configured, running in local mode.",
      });
    }

    const snapshot = await firestore
      .collection("notification_broadcasts")
      .orderBy("createdMillis", "desc")
      .limit(50)
      .get();

    const broadcasts = snapshot.docs.map((doc) => {
      const data = doc.data();
      return {
        id: doc.id,
        title: data.title || "",
        body: data.body || "",
        buttonText: data.buttonText || "",
        targetUrl: data.targetUrl || "",
        targetType: data.targetType || "all",
        actionType: data.actionType || "general",
        sentCount: data.sentCount || 0,
        failedCount: data.failedCount || 0,
        totalRecipients: data.totalRecipients || 0,
        createdMillis: data.createdMillis || (data.createdAt?.toMillis ? data.createdAt.toMillis() : Date.now()),
      };
    });

    return NextResponse.json({
      success: true,
      broadcasts,
    });
  } catch (error: any) {
    console.error("Failed to fetch notification broadcasts:", error);
    return NextResponse.json(
      { success: false, error: error.message || "Failed to load broadcast history" },
      { status: 500 }
    );
  }
}

export async function DELETE(request: NextRequest) {
  try {
    const authResult = await verifyAdminRequest(request);
    if (!authResult.authorized) {
      return errorResponse(authResult.error || "Unauthorized", authResult.status, authResult.detail);
    }

    const { searchParams } = new URL(request.url);
    const id = searchParams.get("id");

    if (!id) {
      return NextResponse.json({ success: false, error: "Missing broadcast id" }, { status: 400 });
    }

    const adminInit = getFirebaseAdmin();
    const { firestore, isConfigured } = adminInit;

    if (!isConfigured || !firestore) {
      return NextResponse.json({ success: true, message: "Local delete" });
    }

    await firestore.collection("notification_broadcasts").doc(id).delete();

    return NextResponse.json({ success: true, message: "Broadcast deleted successfully" });
  } catch (error: any) {
    console.error("Failed to delete notification broadcast:", error);
    return NextResponse.json(
      { success: false, error: error.message || "Failed to delete broadcast" },
      { status: 500 }
    );
  }
}

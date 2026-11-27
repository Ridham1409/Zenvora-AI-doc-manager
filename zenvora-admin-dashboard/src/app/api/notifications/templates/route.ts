import { NextRequest, NextResponse } from "next/server";
import { getFirebaseAdmin } from "@/lib/firebase/admin";
import { verifyAdminRequest } from "@/lib/auth/admin-auth";
import { errorResponse } from "@/lib/api/response";
import * as admin from "firebase-admin";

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
        templates: [],
        message: "Firebase Admin is not configured, running in local mode.",
      });
    }

    const snapshot = await firestore
      .collection("notification_templates")
      .orderBy("createdMillis", "desc")
      .limit(100)
      .get();

    const templates = snapshot.docs.map((doc) => {
      const data = doc.data();
      return {
        id: doc.id,
        name: data.name || "Untitled Template",
        title: data.title || "",
        body: data.body || "",
        buttonText: data.buttonText || "",
        targetUrl: data.targetUrl || "",
        targetType: data.targetType || "all",
        actionType: data.actionType || "general",
        tag: data.tag || "Custom",
        createdMillis: data.createdMillis || Date.now(),
      };
    });

    return NextResponse.json({
      success: true,
      templates,
    });
  } catch (error: any) {
    console.error("Failed to fetch notification templates:", error);
    return NextResponse.json(
      { success: false, error: error.message || "Failed to load templates" },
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

    const data = await request.json();
    const { name, title, body, buttonText, targetUrl, targetType, actionType, tag } = data;

    if (!name || !title || !body) {
      return NextResponse.json(
        { success: false, error: "Template name, title, and body are required." },
        { status: 400 }
      );
    }

    const adminInit = getFirebaseAdmin();
    const { firestore, isConfigured } = adminInit;

    const templateData = {
      name: name.trim(),
      title: title.trim(),
      body: body.trim(),
      buttonText: buttonText?.trim() || null,
      targetUrl: targetUrl?.trim() || null,
      targetType: targetType || "all",
      actionType: actionType || "general",
      tag: tag || "Custom",
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
      createdMillis: Date.now(),
    };

    let docId = Math.random().toString(36).slice(2, 9);
    if (isConfigured && firestore) {
      const ref = await firestore.collection("notification_templates").add(templateData);
      docId = ref.id;
    }

    return NextResponse.json({
      success: true,
      template: { id: docId, ...templateData },
      message: "Template saved successfully!",
    });
  } catch (error: any) {
    console.error("Failed to save notification template:", error);
    return NextResponse.json(
      { success: false, error: error.message || "Failed to save template" },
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
      return NextResponse.json({ success: false, error: "Missing template id" }, { status: 400 });
    }

    const adminInit = getFirebaseAdmin();
    const { firestore, isConfigured } = adminInit;

    if (isConfigured && firestore) {
      await firestore.collection("notification_templates").doc(id).delete();
    }

    return NextResponse.json({ success: true, message: "Template deleted successfully" });
  } catch (error: any) {
    console.error("Failed to delete notification template:", error);
    return NextResponse.json(
      { success: false, error: error.message || "Failed to delete template" },
      { status: 500 }
    );
  }
}

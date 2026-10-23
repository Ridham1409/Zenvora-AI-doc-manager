/**
 * Client-safe Firebase configuration and deep links.
 * All public identifiers are safe for browser bundle.
 * NEVER place server credentials, service accounts, or private keys here.
 */

export const firebaseClientConfig = {
  apiKey: process.env.NEXT_PUBLIC_FIREBASE_API_KEY || "AIzaSyDyfCYfWKAc5MFSBu6hDh1v2kZAwFv6F-s",
  authDomain: process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN || "zenvora-ai-document-manager.firebaseapp.com",
  projectId: process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID || "zenvora-ai-document-manager",
  storageBucket: process.env.NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET || "zenvora-ai-document-manager.firebasestorage.app",
  messagingSenderId: process.env.NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID || "199365697765",
  appId: process.env.NEXT_PUBLIC_FIREBASE_APP_ID || "1:199365697765:android:e0c1c7145f3c19d0ad340c",
};

export const ZENVORA_APP_PACKAGE = "com.zenvora.app";
export const ZENVORA_PROJECT_ID = firebaseClientConfig.projectId;

/**
 * Verified deep links to official Google Firebase & Cloud consoles.
 * Directs administrators directly to the official consoles for live telemetry.
 */
export const CONSOLE_DEEP_LINKS = {
  firebase: `https://console.firebase.google.com/project/${ZENVORA_PROJECT_ID}`,
  crashlytics: `https://console.firebase.google.com/project/${ZENVORA_PROJECT_ID}/crashlytics/app/android:${ZENVORA_APP_PACKAGE}`,
  performance: `https://console.firebase.google.com/project/${ZENVORA_PROJECT_ID}/performance/app/android:${ZENVORA_APP_PACKAGE}`,
  analytics: `https://console.firebase.google.com/project/${ZENVORA_PROJECT_ID}/analytics`,
  authentication: `https://console.firebase.google.com/project/${ZENVORA_PROJECT_ID}/authentication/users`,
  admob: "https://apps.admob.com/v2/home",
  googleCloudCredentials: `https://console.cloud.google.com/apis/credentials?project=${ZENVORA_PROJECT_ID}`,
  googleCloudBigQuery: `https://console.cloud.google.com/bigquery?project=${ZENVORA_PROJECT_ID}`,
};

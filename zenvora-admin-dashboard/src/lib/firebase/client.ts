"use client";

import { initializeApp, getApps, getApp, FirebaseApp } from "firebase/app";
import { getAuth, Auth } from "firebase/auth";
import { firebaseClientConfig } from "./config";

let app: FirebaseApp;
let auth: Auth;

export function getClientFirebaseApp(): FirebaseApp {
  if (getApps().length === 0) {
    app = initializeApp(firebaseClientConfig);
  } else {
    app = getApp();
  }
  return app;
}

export function getClientAuth(): Auth {
  if (!auth) {
    const firebaseApp = getClientFirebaseApp();
    auth = getAuth(firebaseApp);
  }
  return auth;
}

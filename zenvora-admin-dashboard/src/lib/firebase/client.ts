"use client";

import { initializeApp, getApps, getApp, FirebaseApp } from "firebase/app";
import { getAuth, Auth } from "firebase/auth";
import { getFirestore, Firestore } from "firebase/firestore";
import { firebaseClientConfig } from "./config";

let app: FirebaseApp;
let auth: Auth;
let firestore: Firestore;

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

export function getClientFirestore(): Firestore {
  if (!firestore) {
    const firebaseApp = getClientFirebaseApp();
    firestore = getFirestore(firebaseApp);
  }
  return firestore;
}

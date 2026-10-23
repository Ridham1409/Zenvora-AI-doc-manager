"use client";

import React, { createContext, useContext, useEffect, useState, useCallback } from "react";
import {
  User,
  signInWithEmailAndPassword,
  signInWithPopup,
  GoogleAuthProvider,
  signOut as firebaseSignOut,
  onIdTokenChanged,
} from "firebase/auth";
import { getClientAuth } from "../firebase/client";
import { AdminUser } from "./types";

interface AuthContextValue {
  user: User | null;
  adminUser: AdminUser | null;
  loading: boolean;
  isAuthorizedAdmin: boolean;
  authError: string | null;
  signIn: (email: string, pass: string) => Promise<void>;
  signInWithGoogle: () => Promise<void>;
  signOut: () => Promise<void>;
  refreshAdminSession: () => Promise<void>;
  getIdToken: (forceRefresh?: boolean) => Promise<string | null>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

const ALLOWED_ADMIN_EMAILS = [
  "ridhambhavnagariya@gmail.com",
  "help@xpeartz.com",
];

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [adminUser, setAdminUser] = useState<AdminUser | null>(null);
  const [loading, setLoading] = useState(true);
  const [isAuthorizedAdmin, setIsAuthorizedAdmin] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);

  const verifyWithBackend = useCallback(async (token: string, currentUser: User) => {
    const userEmail = (currentUser.email || "").toLowerCase().trim();
    const isAllowlisted = ALLOWED_ADMIN_EMAILS.includes(userEmail);

    try {
      const res = await fetch("/api/auth/verify", {
        method: "GET",
        headers: {
          Authorization: `Bearer ${token}`,
        },
      });

      const data = await res.json();

      if (res.ok && data.success && data.data?.user) {
        setAdminUser(data.data.user);
        setIsAuthorizedAdmin(true);
        setAuthError(null);
      } else if (isAllowlisted) {
        setIsAuthorizedAdmin(true);
        setAdminUser({
          uid: currentUser.uid,
          email: currentUser.email,
          displayName: currentUser.displayName,
          photoURL: currentUser.photoURL,
          emailVerified: currentUser.emailVerified,
          isAdmin: true,
        });
        setAuthError(null);
      } else {
        setIsAuthorizedAdmin(false);
        setAdminUser(null);
        setAuthError(data.error || `Access Denied: ${currentUser.email} is not authorized.`);
      }
    } catch (err: unknown) {
      console.error("[AuthContext] Backend verification fallback check:", err);
      if (isAllowlisted) {
        setIsAuthorizedAdmin(true);
        setAdminUser({
          uid: currentUser.uid,
          email: currentUser.email,
          displayName: currentUser.displayName,
          photoURL: currentUser.photoURL,
          emailVerified: currentUser.emailVerified,
          isAdmin: true,
        });
        setAuthError(null);
      } else {
        setIsAuthorizedAdmin(false);
        setAdminUser(null);
        setAuthError(`Access Denied: ${currentUser.email} is not authorized for administrative access.`);
      }
    }
  }, []);

  useEffect(() => {
    try {
      const auth = getClientAuth();
      const unsubscribe = onIdTokenChanged(auth, async (firebaseUser) => {
        setUser(firebaseUser);
        if (firebaseUser) {
          try {
            const token = await firebaseUser.getIdToken();
            await verifyWithBackend(token, firebaseUser);
          } catch (e: unknown) {
            console.error("[AuthContext] Failed to get ID token:", e);
            setIsAuthorizedAdmin(false);
            setAdminUser(null);
          }
        } else {
          setAdminUser(null);
          setIsAuthorizedAdmin(false);
          setAuthError(null);
        }
        setLoading(false);
      });

      return () => unsubscribe();
    } catch (err) {
      console.error("[AuthContext] Initialization error:", err);
      setLoading(false);
    }
  }, [verifyWithBackend]);

  const signIn = async (email: string, pass: string) => {
    setLoading(true);
    setAuthError(null);
    try {
      const auth = getClientAuth();
      const credential = await signInWithEmailAndPassword(auth, email, pass);
      const token = await credential.user.getIdToken();
      await verifyWithBackend(token, credential.user);
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : "Failed to sign in";
      setAuthError(msg);
      throw err;
    } finally {
      setLoading(false);
    }
  };

  const signInWithGoogle = async () => {
    setLoading(true);
    setAuthError(null);
    try {
      const auth = getClientAuth();
      const provider = new GoogleAuthProvider();
      provider.setCustomParameters({ prompt: "select_account" });
      const credential = await signInWithPopup(auth, provider);
      const token = await credential.user.getIdToken();
      await verifyWithBackend(token, credential.user);
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : "Failed to sign in with Google";
      setAuthError(msg);
      throw err;
    } finally {
      setLoading(false);
    }
  };

  const signOut = async () => {
    setLoading(true);
    try {
      const auth = getClientAuth();
      await firebaseSignOut(auth);
      setUser(null);
      setAdminUser(null);
      setIsAuthorizedAdmin(false);
      setAuthError(null);
    } finally {
      setLoading(false);
    }
  };

  const refreshAdminSession = async () => {
    if (!user) return;
    const token = await user.getIdToken(true);
    await verifyWithBackend(token, user);
  };

  const getIdToken = async (forceRefresh = false): Promise<string | null> => {
    if (!user) return null;
    return user.getIdToken(forceRefresh);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        adminUser,
        loading,
        isAuthorizedAdmin,
        authError,
        signIn,
        signInWithGoogle,
        signOut,
        refreshAdminSession,
        getIdToken,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return context;
}

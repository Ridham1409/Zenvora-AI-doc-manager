import type { Metadata } from "next";
import "./globals.css";
import { AuthProvider } from "../lib/auth/auth-context";

export const metadata: Metadata = {
  title: "Zenvora Admin Console",
  description: "Secure Telemetry & Operations Console for Zenvora AI Document Manager",
  icons: {
    icon: "/favicon.ico",
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className="dark">
      <body className="bg-slate-950 text-slate-100 antialiased min-h-screen selection:bg-zenvora-600 selection:text-white">
        <AuthProvider>{children}</AuthProvider>
      </body>
    </html>
  );
}

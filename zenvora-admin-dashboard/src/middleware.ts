import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";

export function middleware(request: NextRequest) {
  const url = request.nextUrl.clone();
  const ref = url.searchParams.get("ref") || url.searchParams.get("code");

  // If a user clicks an invite link that points to root (/?ref=XYZ or /?code=XYZ),
  // instantly redirect them to the dedicated /refer page which routes to Google Play Store.
  if (url.pathname === "/" && ref) {
    url.pathname = "/refer";
    url.searchParams.set("code", ref);
    return NextResponse.redirect(url);
  }

  return NextResponse.next();
}

export const config = {
  matcher: ["/"],
};

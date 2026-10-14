package android.net;

import android.os.Parcel;
import java.util.Collections;
import java.util.List;

public class TestUri extends Uri {
    private final String uriString;

    public TestUri(String uriString) {
        this.uriString = uriString;
    }

    @Override public int describeContents() { return 0; }
    @Override public void writeToParcel(Parcel dest, int flags) {}

    @Override public boolean isHierarchical() { return false; }
    @Override public boolean isRelative() { return false; }
    @Override public String getScheme() { return "content"; }
    @Override public String getSchemeSpecificPart() { return uriString; }
    @Override public String getEncodedSchemeSpecificPart() { return uriString; }
    @Override public String getAuthority() { return "zenvora"; }
    @Override public String getEncodedAuthority() { return "zenvora"; }
    @Override public String getUserInfo() { return null; }
    @Override public String getEncodedUserInfo() { return null; }
    @Override public String getHost() { return "zenvora"; }
    @Override public int getPort() { return -1; }
    @Override public String getPath() { return "/" + uriString; }
    @Override public String getEncodedPath() { return "/" + uriString; }
    @Override public String getQuery() { return null; }
    @Override public String getEncodedQuery() { return null; }
    @Override public String getFragment() { return null; }
    @Override public String getEncodedFragment() { return null; }
    @Override public List<String> getPathSegments() { return Collections.singletonList(uriString); }
    @Override public String getLastPathSegment() { return uriString; }
    @Override public Builder buildUpon() { return null; }
    @Override public String toString() { return uriString; }
    @Override public int compareTo(Uri other) { return uriString.compareTo(other != null ? other.toString() : ""); }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return uriString.equals(((TestUri) o).uriString);
    }

    @Override public int hashCode() { return uriString.hashCode(); }
}

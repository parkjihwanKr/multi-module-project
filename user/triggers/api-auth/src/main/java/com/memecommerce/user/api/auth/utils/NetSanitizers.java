package com.memecommerce.user.api.auth.utils;

public final class NetSanitizers {
  private NetSanitizers() {}

  public static String sanitizeDomain(String s) {
    if (s == null) return null;
    String t = s.trim()
        .replace("\u200B","")
        .replace("\u200C","")
        .replace("\u200D","")
        .replace("\uFEFF","")
        .replace("\"","");
    return t.endsWith("/") ? t.substring(0, t.length()-1) : t;
  }

  public static String sanitizeUrl(String s) {
    if (s == null) return null;
    return s.trim()
        .replace("\u200B","")
        .replace("\u200C","")
        .replace("\u200D","")
        .replace("\uFEFF","")
        .replace("\"","");
  }
}

package com.memecommerce.user.api.auth.utils;

public final class SecretUtils {
  private SecretUtils() {}

  public static String mask(String s) {
    if (s == null) return null;
    int n = Math.min(6, s.length());
    return s.substring(0, n) + "...(" + s.length() + ")";
  }
}

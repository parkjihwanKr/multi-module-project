package com.memecommerce.common.domain;

public final class DomainStrings {
  private DomainStrings() {}

  /** null -> null, "   " -> null, " a " -> "a" */
  public static String trimToNull(String v) {
    if (v == null) return null;
    String t = v.trim();
    return t.isEmpty() ? null : t;
  }
}
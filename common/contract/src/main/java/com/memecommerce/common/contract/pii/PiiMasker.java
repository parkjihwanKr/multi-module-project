package com.memecommerce.common.contract.pii;

public final class PiiMasker {

  private PiiMasker() {}

  public static String maskName(String value) {
    if (isBlank(value)) return value;

    String trimmed = value.trim();
    int length = trimmed.length();

    if (length == 1) return "*";
    if (length == 2) return trimmed.charAt(0) + "*";

    return trimmed.charAt(0)
        + "*".repeat(length - 2)
        + trimmed.charAt(length - 1);
  }

  public static String maskPhoneNumber(String value) {
    if (isBlank(value)) return value;

    String digits = value.replaceAll("\\D", "");
    if (digits.length() < 7) return value;

    if (digits.length() == 11) {
      return digits.substring(0, 3)
          + "-"
          + "****"
          + "-"
          + digits.substring(7);
    }

    if (digits.length() == 10) {
      return digits.substring(0, 3)
          + "-"
          + "***"
          + "-"
          + digits.substring(6);
    }

    return value;
  }

  public static String maskAddress(String value) {
    if (isBlank(value)) return value;

    String trimmed = value.trim();
    int visible = Math.min(6, trimmed.length());
    return trimmed.substring(0, visible)
        + "*".repeat(Math.max(0, trimmed.length() - visible));
  }

  public static String maskEmail(String value) {
    if (isBlank(value)) return value;

    String trimmed = value.trim();
    int atIndex = trimmed.indexOf("@");
    if (atIndex <= 0) return trimmed;

    String local = trimmed.substring(0, atIndex);
    String domain = trimmed.substring(atIndex);

    if (local.length() == 1) {
      return "*" + domain;
    }

    if (local.length() == 2) {
      return local.charAt(0) + "*" + domain;
    }

    return local.charAt(0)
        + "*".repeat(local.length() - 2)
        + local.charAt(local.length() - 1)
        + domain;
  }

  private static boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }
}
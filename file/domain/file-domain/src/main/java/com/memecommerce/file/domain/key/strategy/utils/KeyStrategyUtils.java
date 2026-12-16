package com.memecommerce.file.domain.key.strategy.utils;

import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;

public final class KeyStrategyUtils {

  private KeyStrategyUtils() {}

  public static String extOf(String filename) {
    if (filename == null) {
      return null;
    }

    String base = filename;

    int queryIndex = base.indexOf('?');
    if (queryIndex >= 0) {
      base = base.substring(0, queryIndex);
    }

    int hashIndex = base.indexOf('#');
    if (hashIndex >= 0) {
      base = base.substring(0, hashIndex);
    }

    int slashIndex = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
    if (slashIndex >= 0) {
      base = base.substring(slashIndex + 1);
    }

    int dotIndex = base.lastIndexOf('.');
    if (dotIndex < 0 || dotIndex == base.length() - 1) {
      return null;
    }

    return base.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
  }

  public static String ymPath() {
    return YearMonth.now(ZoneOffset.UTC).toString().replace("-", "/");
  }

  public static String randName(String ext) {
    if (isBlank(ext)) {
      return UUID.randomUUID().toString();
    }
    return UUID.randomUUID() + "." + ext;
  }

  public static String sanitizeProductName(String raw) {
    if (raw == null) {
      return "";
    }

    String normalized = raw.trim().toLowerCase(Locale.ROOT);
    normalized = normalized.replaceAll("\\s+", " ");
    normalized = normalized.replace("/", " ").replace("\\", " ");
    normalized = normalized.replaceAll("[^a-z0-9\\- _]", "");
    normalized = normalized.trim().replaceAll("\\s+", "_");
    return normalized;
  }

  public static String normalize(String value) {
    return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
  }

  public static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}

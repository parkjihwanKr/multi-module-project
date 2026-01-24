package com.memecommerce.file.domain.entity;

import java.util.Locale;

public enum FileType {
  ROLE_DOC("role-doc"),
  PRODUCT_IMAGE("product-image"),
  PRODUCT_CERTIFICATE("product-cert");

  private final String value;

  FileType(String value) { this.value = value; }

  public String value() { return value; }

  public static FileType from(String raw) {
    if (raw == null) return null;
    String v = raw.trim().toLowerCase(Locale.ROOT);
    for (FileType t : values()) {
      if (t.value.equals(v)) return t;
    }
    throw new IllegalArgumentException("Unknown fileType: " + raw);
  }
}

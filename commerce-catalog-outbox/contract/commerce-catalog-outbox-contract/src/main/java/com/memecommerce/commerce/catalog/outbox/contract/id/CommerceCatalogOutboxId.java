package com.memecommerce.commerce.catalog.outbox.contract.id;

import java.util.Objects;

public final class CommerceCatalogOutboxId {

  private final String value;

  private CommerceCatalogOutboxId(String value) {
    this.value = requireText(value);
  }

  public static CommerceCatalogOutboxId from(String value) {
    return new CommerceCatalogOutboxId(value);
  }

  public String getValue() {
    return value;
  }

  private static String requireText(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("Commerce Catalog Outbox ID는 필수입니다.");
    }

    return value.trim();
  }

  @Override
  public boolean equals(Object object) {
    if (this == object) {
      return true;
    }

    if (!(object instanceof CommerceCatalogOutboxId other)) {
      return false;
    }

    return value.equals(other.value);
  }

  @Override
  public int hashCode() {
    return Objects.hash(value);
  }

  @Override
  public String toString() {
    return value;
  }
}
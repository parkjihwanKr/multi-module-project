package com.memecommerce.payment.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum PaymentProviderStatus {
  DONE("DONE"),
  FAILED("FAILED"),
  CANCELED("CANCELED"),
  PARTIAL_CANCELED("PARTIAL_CANCELED"),
  ABORTED("ABORTED"),
  UNKNOWN("UNKNOWN");

  private final String code;

  PaymentProviderStatus(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  public boolean isDone() {
    return this == DONE;
  }

  @JsonCreator
  public static PaymentProviderStatus from(String value) {
    if (value == null || value.isBlank()) return UNKNOWN;
    String normalized = value.trim().toUpperCase(Locale.ROOT);
    for (PaymentProviderStatus status : values()) {
      if (status.code.equals(normalized)) return status;
    }
    return UNKNOWN;
  }
}

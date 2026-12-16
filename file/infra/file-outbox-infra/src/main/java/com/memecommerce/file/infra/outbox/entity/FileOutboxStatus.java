package com.memecommerce.file.infra.outbox.entity;

import java.util.Arrays;
import lombok.Getter;

@Getter
public enum FileOutboxStatus {
  WAITING_FOR_UPLOAD("WAITING_FOR_UPLOAD"),
  PENDING("PENDING"),
  PROCESSING("PROCESSING"),
  DONE("DONE"),
  TERMINAL_FAILED("TERMINAL_FAILED"),
  FAILED("FAILED");

  private final String code;

  FileOutboxStatus(String code) {
    this.code = code;
  }

  public static FileOutboxStatus from(String value) {
    if (value == null || value.isBlank()) {
      return PENDING;
    }

    String normalized = value.trim();

    return Arrays.stream(values())
        .filter(
            status ->
                status.name().equalsIgnoreCase(normalized)
                    || status.code.equalsIgnoreCase(normalized))
        .findFirst()
        .orElse(PENDING);
  }
}

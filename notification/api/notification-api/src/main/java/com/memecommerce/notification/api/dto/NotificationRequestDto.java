package com.memecommerce.notification.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

public class NotificationRequestDto {

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class DeleteDto {
    @NotNull(message = "idList는 필수입니다.")
    private final List<String> idList;

    private final String reason;
    private final String requestedAt;
    private final String idempotencyKey;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class MarkReadListDto {
    @NotNull(message = "idList는 필수입니다.")
    private final List<String> idList;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class SendBroadcastDto {
    @NotBlank(message = "title은 필수입니다.")
    private final String title;

    @NotBlank(message = "message는 필수입니다.")
    private final String message;

    @NotBlank(message = "channel은 필수입니다.")
    private final String channel;

    @NotBlank(message = "audienceType은 필수입니다.")
    private final String audienceType;

    private final String targetKey;

    @NotBlank(message = "broadcastId는 필수입니다.")
    private final String broadcastId;

    private final String severity;
    private final String templateCode;
    private final String dedupeKey;
    private final String metadataJson;
    private final String payloadJson;
    private final String scheduledAt;
    private final String expiresAt;
  }
}

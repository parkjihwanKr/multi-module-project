package com.memecommerce.notification.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class NotificationRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class DeleteDto {
    @NotNull(message = "idList는 필수입니다.")
    private List<String> idList;

    private String reason;
    private String requestedAt;
    private String idempotencyKey;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class MarkReadListDto {
    @NotNull(message = "idList는 필수입니다.")
    private List<String> idList;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class SendBroadcastDto {
    @NotBlank(message = "title은 필수입니다.")
    private String title;

    @NotBlank(message = "message는 필수입니다.")
    private String message;

    @NotBlank(message = "channel은 필수입니다.")
    private String channel;

    @NotBlank(message = "audienceType은 필수입니다.")
    private String audienceType;

    private String targetKey;

    @NotBlank(message = "broadcastId는 필수입니다.")
    private String broadcastId;

    private String severity;
    private String templateCode;
    private String dedupeKey;
    private String metadataJson;
    private String payloadJson;
    private String scheduledAt;
    private String expiresAt;
  }
}

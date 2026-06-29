package com.memecommerce.memeemoji.contract.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiDraftResponse {

  private final String id;
  private final String name;
  private final MemeEmojiPackStatus status;
  private final String reason;
  private final String updatedAt;

  @Builder
  private RejectMemeEmojiDraftResponse(
      String id,
      String name,
      MemeEmojiPackStatus status,
      String reason,
      Instant updatedAt) {
    this.id = id;
    this.name = name;
    this.status = status;
    this.reason = reason;
    this.updatedAt = toIsoInstantString(updatedAt);
  }

  public static RejectMemeEmojiDraftResponse of(
      String id,
      String name,
      MemeEmojiPackStatus status,
      String reason,
      Instant updatedAt) {
    return RejectMemeEmojiDraftResponse.builder()
        .id(id)
        .name(name)
        .status(status)
        .reason(reason)
        .updatedAt(updatedAt)
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
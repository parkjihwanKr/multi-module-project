package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiFinalResponse {

  private final String id;
  private final String name;
  private final MemeEmojiPackStatus status;
  private final String reason;
  private final String updatedAt;

  @Builder
  private RejectMemeEmojiFinalResponse(
      String id, String name, MemeEmojiPackStatus status, String reason, Instant updatedAt) {
    this.id = id;
    this.name = name;
    this.status = status;
    this.reason = reason;
    this.updatedAt = toIsoInstantString(updatedAt);
  }

  public static RejectMemeEmojiFinalResponse from(MemeEmojiPack memeEmojiPack) {
    return RejectMemeEmojiFinalResponse.builder()
        .id(memeEmojiPack.getId())
        .name(memeEmojiPack.getName())
        .status(memeEmojiPack.getStatus())
        .reason(memeEmojiPack.getReason() == null ? null : memeEmojiPack.getReason().getCode())
        .updatedAt(memeEmojiPack.getUpdatedAt())
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}

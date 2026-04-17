package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiDraftResponse {

  private final String id;
  private final String name;
  private final MemeEmojiStatus status;
  private final String reason;
  private final String updatedAt;

  @Builder
  private RejectMemeEmojiDraftResponse(
      String id, String name, MemeEmojiStatus status, String reason, Instant updatedAt){
    this.id = id;
    this.name = name;
    this.status = status;
    this.reason = reason;
    this.updatedAt = toIsoInstantString(updatedAt);
  }

  public static RejectMemeEmojiDraftResponse from(MemeEmoji memeEmoji){
    return RejectMemeEmojiDraftResponse.builder()
        .id(memeEmoji.getId())
        .name(memeEmoji.getName())
        .status(memeEmoji.getStatus())
        .reason(memeEmoji.getReason() == null ? null : memeEmoji.getReason().getCode())
        .updatedAt(memeEmoji.getUpdatedAt())
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}

package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.usecase.result.RejectMemeEmojiTxnResult;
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
      String id, String name, MemeEmojiPackStatus status, String reason, Instant updatedAt){
    this.id = id;
    this.name = name;
    this.status = status;
    this.reason = reason;
    this.updatedAt = toIsoInstantString(updatedAt);
  }

    public static RejectMemeEmojiDraftResponse from(RejectMemeEmojiTxnResult rejectResult){
      return RejectMemeEmojiDraftResponse.builder()
          .id(rejectResult.getId())
          .name(rejectResult.getName())
          .status(rejectResult.getStatus())
          .reason(rejectResult.getReason() == null ? null : rejectResult.getReason().getCode())
          .updatedAt(rejectResult.getUpdatedAt())
          .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}

package com.memecommerce.emoji.port.usecase.result;

import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ApproveEmojiTxnResult {

  private final String id;
  private final String ownerSub;
  private final String name;
  private final EmojiPackStatus status;
  private final Instant updatedAt;

  @Builder
  private ApproveEmojiTxnResult(
      String id,
      String ownerSub,
      String name,
      EmojiPackStatus status,
      Instant updatedAt
  ) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.name = name;
    this.status = status;
    this.updatedAt = updatedAt;
  }

  public static ApproveEmojiTxnResult of(
      String id,
      String ownerSub,
      String name,
      EmojiPackStatus status,
      Instant updatedAt
  ) {
    return ApproveEmojiTxnResult.builder()
        .id(id)
        .ownerSub(ownerSub)
        .name(name)
        .status(status)
        .updatedAt(updatedAt)
        .build();
  }
}

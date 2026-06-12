package com.memecommerce.memeemoji.port.usecase.result;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiTxnResult {

  private final String id;
  private final String ownerSub;
  private final MemeEmojiPackStatus status;
  private final String name;
  private final Instant updatedAt;

  @Builder
  private ApproveMemeEmojiTxnResult(
      String id, String ownerSub, MemeEmojiPackStatus status, String name, Instant updatedAt) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.status = status;
    this.name = name;
    this.updatedAt = updatedAt;
  }

  public static ApproveMemeEmojiTxnResult of() {
    return ApproveMemeEmojiTxnResult.builder().build();
  }

  public static ApproveMemeEmojiTxnResult of(
      String id, String ownerSub, MemeEmojiPackStatus status, String name, Instant updatedAt) {
    return ApproveMemeEmojiTxnResult.builder()
        .id(id)
        .ownerSub(ownerSub)
        .status(status)
        .name(name)
        .updatedAt(updatedAt)
        .build();
  }
}

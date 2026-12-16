package com.memecommerce.emoji.port.usecase.result;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PatchEmojiPackTxnResult {

  private final String id;
  private final Long ver;
  private final Instant patchedAt;

  @Builder
  private PatchEmojiPackTxnResult(String id, Long ver, Instant patchedAt) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ver = ValidationAssert.requireNonNull("ver", ver);
    this.patchedAt = ValidationAssert.requireNonNull("patchedAt", patchedAt);
  }

  public static PatchEmojiPackTxnResult of(String id, Long ver, Instant patchedAt) {
    return PatchEmojiPackTxnResult.builder()
        .id(id)
        .ver(ver)
        .patchedAt(patchedAt)
        .build();
  }
}
package com.memecommerce.memeemoji.port.usecase.result;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCommissionRejectReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiTxnResult {

  private final String id;
  private final String ownerSub;
  private final MemeEmojiPackStatus status;
  private final MemeEmojiPackCommissionRejectReason reason;
  private final String rejectReasonDetails;
  private final String name;
  private final Instant updatedAt;

  @Builder
  private RejectMemeEmojiTxnResult(
      String id, String ownerSub, MemeEmojiPackStatus status,
      MemeEmojiPackCommissionRejectReason reason, String rejectReasonDetails,
      String name, Instant updatedAt) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.status = status;
    this.reason = reason;
    this.rejectReasonDetails = rejectReasonDetails;
    this.name = name;
    this.updatedAt = updatedAt;
  }

  public static RejectMemeEmojiTxnResult of() {
    return RejectMemeEmojiTxnResult.builder().build();
  }

  public static RejectMemeEmojiTxnResult of(
      String id, String ownerSub, MemeEmojiPackStatus status,
      MemeEmojiPackCommissionRejectReason reason, String rejectReasonDetails,
      String name, Instant updatedAt) {
    return RejectMemeEmojiTxnResult.builder()
        .id(id)
        .ownerSub(ownerSub)
        .status(status)
        .name(name)
        .updatedAt(updatedAt)
        .reason(reason)
        .rejectReasonDetails(rejectReasonDetails)
        .build();
  }
}

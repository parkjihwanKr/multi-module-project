package com.memecommerce.memeemoji.port.usecase.command.txn;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCommissionRejectReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiFinalTxnCommand {

  private final String id;
  private final String ownerSub;
  private final String name;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiPackStatus fromStatus;
  private final MemeEmojiPackCommissionRejectReason reason;
  private final String reasonDetails;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;
  private final boolean decreaseRequestLimit;
  private final long expectedVer;
  private final String catalogOutboxId;
  private final String catalogPayloadToJson;

  @Builder
  private RejectMemeEmojiFinalTxnCommand(
      String id,
      String ownerSub,
      String name,
      MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus,
      MemeEmojiPackCommissionRejectReason reason,
      String reasonDetails,
      List<MemeEmojiImageRef> memeEmojiImageRefs,
      boolean decreaseRequestLimit,
      long expectedVer,
      String catalogOutboxId,
      String catalogPayloadToJson) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.reason = ValidationAssert.requireNonNull("reason", reason);
    this.reasonDetails = reasonDetails;
    this.memeEmojiImageRefs = MemeEmojiAssert.requireFinalImageRefs(memeEmojiImageRefs);
    this.decreaseRequestLimit = decreaseRequestLimit;
    this.expectedVer = ValidationAssert.requirePositive("expectedVer", expectedVer);
    this.catalogOutboxId = ValidationAssert.requireNonBlank("catalogOutboxId", catalogOutboxId);
    this.catalogPayloadToJson =
        ValidationAssert.requireNonBlank("catalogPayloadToJson", catalogPayloadToJson);
  }

  public static RejectMemeEmojiFinalTxnCommand of(
      String id,
      String ownerSub,
      String name,
      MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus,
      MemeEmojiPackCommissionRejectReason reason,
      String reasonDetails,
      List<MemeEmojiImageRef> memeEmojiImageRefs,
      boolean decreaseRequestLimit,
      long expectedVer,
      String catalogOutboxId,
      String catalogPayloadToJson) {
    return RejectMemeEmojiFinalTxnCommand.builder()
        .id(id)
        .ownerSub(ownerSub)
        .name(name)
        .actor(actor)
        .fromStatus(fromStatus)
        .reason(reason)
        .reasonDetails(reasonDetails)
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .decreaseRequestLimit(decreaseRequestLimit)
        .expectedVer(expectedVer)
        .catalogOutboxId(catalogOutboxId)
        .catalogPayloadToJson(catalogPayloadToJson)
        .build();
  }
}

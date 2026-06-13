package com.memecommerce.memeemoji.port.usecase.command.txn;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiDraftTxnCommand {
  private final String id;
  private final String ownerSub;
  private final String name;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiPackStatus fromStatus;
  private final MemeEmojiPackStatus toStatus;
  private final long expectedVer;
  private final String catalogOutboxId;
  private final String catalogPayloadToJson;

  @Builder
  private ApproveMemeEmojiDraftTxnCommand(
      String id, String ownerSub, String name, MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus, MemeEmojiPackStatus toStatus,
      long expectedVer, String catalogOutboxId, String catalogPayloadToJson) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.toStatus = ValidationAssert.requireNonNull("toStatus", toStatus);
    this.expectedVer = ValidationAssert.requirePositive("expectedVer", expectedVer);
    this.catalogOutboxId = ValidationAssert.requireNonBlank("catalogOutboxId", catalogOutboxId);
    this.catalogPayloadToJson =
        ValidationAssert.requireNonBlank("catalogPayloadToJson", catalogPayloadToJson);
  }

  public static ApproveMemeEmojiDraftTxnCommand of(
      String id, String ownerSub, String name, MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus, MemeEmojiPackStatus toStatus,
      long expectedVer, String catalogOutboxId, String catalogPayloadToJson) {
    return ApproveMemeEmojiDraftTxnCommand.builder()
        .id(id)
        .ownerSub(ownerSub)
        .name(name)
        .actor(actor)
        .fromStatus(fromStatus)
        .toStatus(toStatus)
        .expectedVer(expectedVer)
        .catalogOutboxId(catalogOutboxId)
        .catalogPayloadToJson(catalogPayloadToJson)
        .build();
  }
}

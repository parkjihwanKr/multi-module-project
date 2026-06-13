package com.memecommerce.memeemoji.port.usecase.command.txn;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiFinalTxnCommand {

  private final String id;
  private final String ownerSub;
  private final String name;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiPackStatus fromStatus;
  private final MemeEmojiPackStatus toStatus;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;
  private final long expectedVer;
  private final String catalogOutboxId;
  private final String catalogPayloadToJson;

  @Builder
  private ApproveMemeEmojiFinalTxnCommand(
      String id,
      String ownerSub,
      String name,
      MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus,
      MemeEmojiPackStatus toStatus,
      List<MemeEmojiImageRef> memeEmojiImageRefs,
      long expectedVer,
      String catalogOutboxId,
      String catalogPayloadToJson) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.toStatus = ValidationAssert.requireNonNull("toStatus", toStatus);
    this.memeEmojiImageRefs = MemeEmojiAssert.requireMemeEmojiImageRefs(memeEmojiImageRefs);
    this.expectedVer = ValidationAssert.requirePositive("expectedVer", expectedVer);
    this.catalogOutboxId = ValidationAssert.requireNonBlank("catalogOutboxId", catalogOutboxId);
    this.catalogPayloadToJson =
        ValidationAssert.requireNonBlank("catalogPayloadToJson", catalogPayloadToJson);
  }

  public static ApproveMemeEmojiFinalTxnCommand of(
      String id,
      String ownerSub,
      String name,
      MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus,
      MemeEmojiPackStatus toStatus,
      List<MemeEmojiImageRef> memeEmojiImageRefs,
      long expectedVer,
      String catalogOutboxId,
      String catalogPayloadToJson) {
    return ApproveMemeEmojiFinalTxnCommand.builder()
        .id(id)
        .ownerSub(ownerSub)
        .name(name)
        .actor(actor)
        .fromStatus(fromStatus)
        .toStatus(toStatus)
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .expectedVer(expectedVer)
        .catalogOutboxId(catalogOutboxId)
        .catalogPayloadToJson(catalogPayloadToJson)
        .build();
  }
}

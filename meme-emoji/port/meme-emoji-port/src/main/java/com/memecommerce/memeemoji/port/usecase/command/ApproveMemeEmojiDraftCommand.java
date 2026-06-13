package com.memecommerce.memeemoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiDraftCommand {
  private final String id;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiPackStatus fromStatus;
  private final MemeEmojiPackStatus toStatus;

  @Builder
  private ApproveMemeEmojiDraftCommand(
      String id, MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus, MemeEmojiPackStatus toStatus) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.toStatus = ValidationAssert.requireNonNull("toStatus", toStatus);
  }

  public static ApproveMemeEmojiDraftCommand of(
      String id, MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus, MemeEmojiPackStatus toStatus) {
    return ApproveMemeEmojiDraftCommand.builder()
        .id(id)
        .actor(actor)
        .fromStatus(fromStatus)
        .toStatus(toStatus)
        .build();
  }
}

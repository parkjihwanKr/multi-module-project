package com.memecommerce.emoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.decision.ApproveEmojiPackImageDecision;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveEmojiPackCommand {
  private final String id;
  private final String sub;
  private final List<EmojiImageRef> emojiImageRefs;
  private final List<ApproveEmojiPackImageDecision> imageDecisions;
  private final Long expectedVer;

  @Builder
  private ApproveEmojiPackCommand(
      String id, String sub, List<EmojiImageRef> emojiImageRefs,
      List<ApproveEmojiPackImageDecision> imageDecisions, Long expectedVer){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    if (emojiImageRefs == null || emojiImageRefs.isEmpty())
      throw new EmojiCustomException(EmojiExceptionCode.REQUIRED_IMAGE_FILE);
    if (imageDecisions == null || imageDecisions.isEmpty())
      throw new EmojiCustomException(EmojiExceptionCode.REQUIRED_IMAGE_DECISIONS);
    if (expectedVer == null || expectedVer <= 0L)
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, "expectedVer");
    this.emojiImageRefs = emojiImageRefs;
    this.imageDecisions = imageDecisions;
    this.expectedVer = expectedVer;
  }

  public static ApproveEmojiPackCommand of(
      String id,
      String sub,
      List<EmojiImageRef> emojiImageRefs,
      List<ApproveEmojiPackImageDecision> imageDecisions,
      Long expectedVer){
    return ApproveEmojiPackCommand.builder()
        .id(id)
        .sub(sub)
        .emojiImageRefs(emojiImageRefs)
        .imageDecisions(imageDecisions)
        .expectedVer(expectedVer)
        .build();
  }

  public static ApproveEmojiPackCommand from(ApproveEmojiPackRequest request, EmojiPack emojiPack){
    return ApproveEmojiPackCommand.builder()
        .id(request.getId())
        .sub(request.getSub())
        .emojiImageRefs(emojiPack.getEmojiImageRefs())
        .imageDecisions(request.getImageDecisions())
        .expectedVer(emojiPack.getVer())
        .build();
  }
}

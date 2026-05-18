package com.memecommerce.reaction.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateReactionRequest {

  private final String sub;
  private final ReactionTargetType targetType;
  private final String targetId;
  private final String emojiId;
  private final String memeEmojiId;

  @Builder
  private CreateReactionRequest(
      String sub, ReactionTargetType targetType, String targetId, String emojiId,
      String memeEmojiId) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.targetType = ValidationAssert.requireNonNull("targetType", targetType);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    String trimmedEmojiId = ValidationAssert.trimToNull(emojiId);
    String trimmedMemeEmojiId = ValidationAssert.trimToNull(memeEmojiId);
    ValidationAssert.requireTrue(
        isOnlyOneEmojiSelected(trimmedEmojiId, trimmedMemeEmojiId),
        "memeEmojiId or emojiId must be selected exclusively.");
    this.emojiId = trimmedEmojiId;
    this.memeEmojiId = trimmedMemeEmojiId;
  }

  public static CreateReactionRequest of(
      String sub, ReactionTargetType targetType, String targetId, String emojiId,
      String memeEmojiId) {
    return CreateReactionRequest.builder()
        .sub(sub)
        .targetType(targetType)
        .targetId(targetId)
        .emojiId(emojiId)
        .memeEmojiId(memeEmojiId)
        .build();
  }

  public static CreateReactionRequest of(
      String sub, String targetType, String targetId, String emojiId, String memeEmojiId) {
    return of(sub, ReactionTargetType.from(targetType), targetId, emojiId, memeEmojiId);
  }

  private static boolean isOnlyOneEmojiSelected(String emojiId, String memeEmojiId) {
    boolean hasMemeEmojiId = memeEmojiId != null && !memeEmojiId.isBlank();
    boolean hasEmojiId = emojiId != null && !emojiId.isBlank();
    return hasMemeEmojiId ^ hasEmojiId;
  }
}

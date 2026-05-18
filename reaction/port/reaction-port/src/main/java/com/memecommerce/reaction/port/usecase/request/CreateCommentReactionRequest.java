package com.memecommerce.reaction.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateCommentReactionRequest {

  private final String sub;
  private final String commentId;
  private final String emojiId;
  private final String memeEmojiId;

  @Builder
  private CreateCommentReactionRequest(
      String sub, String commentId, String emojiId, String memeEmojiId) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.commentId = ValidationAssert.requireNonBlank("commentId", commentId);
    String trimmedEmojiId = ValidationAssert.trimToNull(emojiId);
    String trimmedMemeEmojiId = ValidationAssert.trimToNull(memeEmojiId);
    ValidationAssert.requireTrue(
        isOnlyOneEmojiSelected(trimmedEmojiId, trimmedMemeEmojiId),
        "memeEmojiId 또는 emojiId 중 하나만 선택해야 합니다.");
    this.emojiId = trimmedEmojiId;
    this.memeEmojiId = trimmedMemeEmojiId;
  }

  public static CreateCommentReactionRequest of(
      String sub, String commentId, String emojiId, String memeEmojiId){
    return CreateCommentReactionRequest.builder()
        .sub(sub)
        .commentId(commentId)
        .emojiId(emojiId)
        .memeEmojiId(memeEmojiId)
        .build();
  }

  private static boolean isOnlyOneEmojiSelected(String emojiId, String memeEmojiId) {
    boolean hasMemeEmojiId = memeEmojiId != null && !memeEmojiId.isBlank();
    boolean hasEmojiId = emojiId != null && !emojiId.isBlank();
    return hasMemeEmojiId ^ hasEmojiId;
  }
}

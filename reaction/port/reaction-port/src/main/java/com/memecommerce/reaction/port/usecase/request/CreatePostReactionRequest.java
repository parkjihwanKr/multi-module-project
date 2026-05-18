package com.memecommerce.reaction.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreatePostReactionRequest {

  private final String sub;
  private final String postId;
  private final String emojiId;
  private final String memeEmojiId;

  @Builder
  private CreatePostReactionRequest(
      String sub, String postId, String emojiId, String memeEmojiId) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.postId = ValidationAssert.requireNonBlank("postId", postId);
    String trimmedEmojiId = ValidationAssert.trimToNull(emojiId);
    String trimmedMemeEmojiId = ValidationAssert.trimToNull(memeEmojiId);
    ValidationAssert.requireTrue(
        isOnlyOneEmojiSelected(trimmedEmojiId, trimmedMemeEmojiId),
        "memeEmojiId 또는 emojiId 중 하나만 선택해야 합니다.");
    this.emojiId = trimmedEmojiId;
    this.memeEmojiId = trimmedMemeEmojiId;
  }

  public static CreatePostReactionRequest of(
      String sub, String postId, String emojiId, String memeEmojiId){
    return CreatePostReactionRequest.builder()
        .sub(sub)
        .postId(postId)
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

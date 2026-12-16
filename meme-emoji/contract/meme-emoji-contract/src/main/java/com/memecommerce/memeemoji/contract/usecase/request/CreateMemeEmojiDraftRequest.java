package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class CreateMemeEmojiDraftRequest {
  private final String emojiPackId;
  private final String memeId;
  private final String sub;
  private final String ownerNickname;
  private final String description;

  private CreateMemeEmojiDraftRequest(
      String emojiPackId, String memeId, String sub, String ownerNickname, String description) {
    this.emojiPackId = ValidationAssert.requireNonBlank("emojiPackId", emojiPackId);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.ownerNickname = ValidationAssert.requireNonBlank("ownerNickname", ownerNickname);
    ContentTextAssert.requireDescription("설명", description);
    this.description = ValidationAssert.requireNonBlank("description", description);
  }

  public static CreateMemeEmojiDraftRequest of(
      String emojiPackId, String memeId, String sub, String ownerNickname, String description) {
    return new CreateMemeEmojiDraftRequest(emojiPackId, memeId, sub, ownerNickname, description);
  }
}

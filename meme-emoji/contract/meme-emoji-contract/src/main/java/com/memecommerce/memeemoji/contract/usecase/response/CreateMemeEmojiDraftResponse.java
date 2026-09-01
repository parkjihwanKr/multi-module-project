package com.memecommerce.memeemoji.contract.usecase.response;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import lombok.Getter;

@Getter
public final class CreateMemeEmojiDraftResponse {
  private final String id;
  private final String emojiPackId;
  private final String memeId;
  private final String sub;
  private final String description;
  private final String status;
  private final String createdAt;

  private CreateMemeEmojiDraftResponse(MemeEmojiPack memeEmojiPack) {
    this.id = memeEmojiPack.getId();
    this.emojiPackId = memeEmojiPack.getEmojiId();
    this.memeId = memeEmojiPack.getMemeId();
    this.sub = memeEmojiPack.getOwnerSub();
    this.description = memeEmojiPack.getDescription();
    this.status = memeEmojiPack.getStatus().getCode();
    this.createdAt = UseCaseSupport.isoInstant(memeEmojiPack.getCreatedAt());
  }

  public static CreateMemeEmojiDraftResponse from(MemeEmojiPack memeEmojiPack) {
    return new CreateMemeEmojiDraftResponse(memeEmojiPack);
  }
}

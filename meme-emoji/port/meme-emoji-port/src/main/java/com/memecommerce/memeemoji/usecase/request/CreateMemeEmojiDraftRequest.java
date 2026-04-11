package com.memecommerce.memeemoji.usecase.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiDraftRequest {

  private final String sub;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final String details;
  @Builder
  private CreateMemeEmojiDraftRequest(
      String sub, String memeId, String emojiId, String name, String description, String details){
    this.sub = sub;
    this.memeId = memeId;
    this.emojiId = emojiId;
    this.name = name;
    this.description = description;
    this.details = details;
  }

  public static CreateMemeEmojiDraftRequest of(
      String sub, String memeId, String emojiId, String name, String description, String details){
    return CreateMemeEmojiDraftRequest.builder()
        .sub(sub)
        .memeId(memeId)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .details(details)
        .build();
  }
}

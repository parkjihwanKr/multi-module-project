package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteMemeEmojiRequest {

  private final String id;
  private final String sub;
  private final boolean isDeleted;

  @Builder
  private DeleteMemeEmojiRequest(String id, String sub, boolean isDeleted){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.isDeleted = isDeleted;
  }
  public static DeleteMemeEmojiRequest of(String id, String sub, boolean isDeleted){
    return DeleteMemeEmojiRequest.builder()
        .id(id)
        .sub(sub)
        .isDeleted(isDeleted)
        .build();
  }
}

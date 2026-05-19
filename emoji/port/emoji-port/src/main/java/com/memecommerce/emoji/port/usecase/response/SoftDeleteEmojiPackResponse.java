package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteEmojiPackResponse {
  private final String id;
  private final String deletedAt;
  private final boolean isDeleted;
  private final String status;

  @Builder
  private SoftDeleteEmojiPackResponse(
      String id, String deletedAt, boolean isDeleted, String status){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.deletedAt = ValidationAssert.requireNonBlank("deletedAt", deletedAt);
    this.isDeleted = isDeleted;
    this.status = ValidationAssert.requireNonBlank("status", status);
  }

  public static SoftDeleteEmojiPackResponse from(EmojiPack emojiPack){
    return SoftDeleteEmojiPackResponse.builder()
        .id(emojiPack.getId())
        .isDeleted(emojiPack.getIsDeleted())
        .deletedAt(emojiPack.getDeletedAt().toString())
        .status(emojiPack.getStatus().getCode())
        .build();
  }

  // null
  public static SoftDeleteEmojiPackResponse noContent(){
    return SoftDeleteEmojiPackResponse.builder().build();
  }
}

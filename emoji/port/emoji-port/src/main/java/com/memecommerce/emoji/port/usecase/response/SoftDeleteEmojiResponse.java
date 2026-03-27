package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.emoji.domain.entity.Emoji;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteEmojiResponse {
  private final String id;
  private final String deletedAt;
  private final boolean isDeleted;
  private final String status;

  @Builder
  private SoftDeleteEmojiResponse(
      String id, String deletedAt, boolean isDeleted, String status){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.deletedAt = ValidationAssert.requireNonBlank("deletedAt", deletedAt);
    this.isDeleted = isDeleted;
    this.status = ValidationAssert.requireNonBlank("status", status);
  }

  public static SoftDeleteEmojiResponse from(Emoji emoji){
    return SoftDeleteEmojiResponse.builder()
        .id(emoji.getId())
        .isDeleted(emoji.getIsDeleted())
        .deletedAt(emoji.getDeletedAt().toString())
        .status(emoji.getStatus().getCode())
        .build();
  }

  // null
  public static SoftDeleteEmojiResponse noContent(){
    return SoftDeleteEmojiResponse.builder().build();
  }
}

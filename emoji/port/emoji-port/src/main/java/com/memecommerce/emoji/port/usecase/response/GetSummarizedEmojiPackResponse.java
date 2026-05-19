package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetSummarizedEmojiPackResponse {
  private final String id;
  private final String name;
  private final String description;
  private final String ownerSub;
  private final String status;
  private final String primaryImageKey;
  private final String createdAt;

  @Builder
  private GetSummarizedEmojiPackResponse(
      String id, String name, String description, String ownerSub,
      String status, String primaryImageKey, String createdAt) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.ownerSub = ownerSub;
    this.status = status;
    this.primaryImageKey = primaryImageKey;
    this.createdAt = createdAt;
  }

  public static GetSummarizedEmojiPackResponse from(EmojiPack summarizedEmojiPack) {
    return GetSummarizedEmojiPackResponse.builder()
        .id(summarizedEmojiPack.getId())
        .name(summarizedEmojiPack.getName())
        .description(summarizedEmojiPack.getDescription())
        .ownerSub(summarizedEmojiPack.getOwnerSub())
        .status(summarizedEmojiPack.getStatus() == null ? null : summarizedEmojiPack.getStatus().getCode())
        .primaryImageKey(summarizedEmojiPack.getPrimaryImageKey())
        .createdAt(summarizedEmojiPack.getCreatedAt().toString())
        .build();
  }

  public static GetSummarizedEmojiPackResponse from(GetSummarizedEmojiResult result) {
    return GetSummarizedEmojiPackResponse.builder()
        .id(result.getId())
        .name(result.getName())
        .description(result.getDescription())
        .ownerSub(result.getOwnerSub())
        .status(result.getStatus())
        .primaryImageKey(result.getPrimaryImageKey())
        .createdAt(result.getCreatedAt())
        .build();
  }
}
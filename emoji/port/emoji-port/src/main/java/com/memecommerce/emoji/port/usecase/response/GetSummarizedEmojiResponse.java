package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetSummarizedEmojiResponse {
  private final String id;
  private final String name;
  private final String description;
  private final String ownerSub;
  private final String status;
  private final String primaryImageKey;
  private final String createdAt;

  @Builder
  private GetSummarizedEmojiResponse(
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

  public static GetSummarizedEmojiResponse from(Emoji summarizedEmoji) {
    return GetSummarizedEmojiResponse.builder()
        .id(summarizedEmoji.getId())
        .name(summarizedEmoji.getName())
        .description(summarizedEmoji.getDescription())
        .ownerSub(summarizedEmoji.getOwnerSub())
        .status(summarizedEmoji.getStatus() == null ? null : summarizedEmoji.getStatus().getCode())
        .primaryImageKey(summarizedEmoji.getPrimaryImageKey())
        .createdAt(summarizedEmoji.getCreatedAt().toString())
        .build();
  }

  public static GetSummarizedEmojiResponse from(GetSummarizedEmojiResult result) {
    return GetSummarizedEmojiResponse.builder()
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
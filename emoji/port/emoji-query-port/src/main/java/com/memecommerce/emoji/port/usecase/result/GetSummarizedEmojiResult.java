package com.memecommerce.emoji.port.usecase.result;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetSummarizedEmojiResult {
  private final String id;
  private final String name;
  private final String description;
  private final String ownerSub;
  private final String status;
  private final String primaryImageKey;
  private final String createdAt;
}

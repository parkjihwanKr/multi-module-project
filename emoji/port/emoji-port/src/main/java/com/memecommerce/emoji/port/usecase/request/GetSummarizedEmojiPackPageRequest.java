package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.emoji.domain.entity.EmojiStatus;
import com.memecommerce.emoji.port.usecase.sort.EmojiSortType;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetSummarizedEmojiPackPageRequest {
  private final PageRequest pageRequest;
  private final EmojiSortType sort;
  private final EmojiStatus status;
  private final String ownerSub;
  private final Boolean mine;

  @Builder
  private GetSummarizedEmojiPackPageRequest(
      PageRequest pageRequest, EmojiSortType sort,
      String ownerSub, String status, Boolean mine) {
    this.pageRequest = pageRequest;
    this.sort = sort == null ? EmojiSortType.LATEST : sort;
    this.ownerSub = ownerSub;
    this.status = EmojiStatus.from(status);
    this.mine = mine != null && mine;
  }

  public static GetSummarizedEmojiPackPageRequest of(
      PageRequest pageRequest, EmojiSortType sort,
      String ownerSub, String status, Boolean mine) {
    return GetSummarizedEmojiPackPageRequest.builder()
        .pageRequest(pageRequest)
        .sort(sort)
        .ownerSub(ownerSub)
        .status(status)
        .mine(mine)
        .build();
  }

  public boolean isMine() {
    return Boolean.TRUE.equals(mine);
  }
}
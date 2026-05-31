package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.port.usecase.sort.EmojiSortType;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetEmojiPackSummaryPageRequest {
  private final PageRequest<G> pageRequest;
  private final EmojiSortType sort;
  private final EmojiPackStatus status;
  private final String ownerSub;
  private final Boolean mine;

  @Builder
  private GetEmojiPackSummaryPageRequest(
      PageRequest<G> pageRequest, EmojiSortType sort,
      String ownerSub, String status, Boolean mine) {
    this.pageRequest = pageRequest;
    this.sort = sort == null ? EmojiSortType.LATEST : sort;
    this.ownerSub = ownerSub;
    this.status = EmojiPackStatus.from(status);
    this.mine = mine != null && mine;
  }

  public static GetEmojiPackSummaryPageRequest of(
      PageRequest<G> pageRequest, EmojiSortType sort,
      String ownerSub, String status, Boolean mine) {
    return GetEmojiPackSummaryPageRequest.builder()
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
package com.memecommerce.memeemoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import com.memecommerce.memeemoji.port.usecase.sort.MemeEmojiSortType;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetMemeEmojiSummaryPageRequest {
  private final PageRequest<G> pageRequest;
  private final MemeEmojiSortType sort;
  private final MemeEmojiPackStatus status;
  private final String ownerSub;
  private final Boolean mine;

  @Builder
  private GetMemeEmojiSummaryPageRequest(
      PageRequest<G> pageRequest, MemeEmojiSortType sort,
      String ownerSub, String status, Boolean mine) {
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.sort = sort == null ? MemeEmojiSortType.LATEST : sort;
    this.ownerSub = ValidationAssert.trimToNull(ownerSub);
    this.status = MemeEmojiPackStatus.fromCode(status);
    this.mine = mine != null && mine;
    MemeEmojiAssert.requireOwnerSubWhenMine(this.mine, this.ownerSub);
  }

  public static GetMemeEmojiSummaryPageRequest of(
      PageRequest<G> pageRequest, MemeEmojiSortType sort,
      String ownerSub, String status, Boolean mine) {
    return GetMemeEmojiSummaryPageRequest.builder()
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

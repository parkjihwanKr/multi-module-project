package com.memecommerce.memeemoji.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.usecase.sort.MemeEmojiSortType;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetSummarizedMemeEmojiPageRequest {
  private final PageRequest pageRequest;
  private final MemeEmojiSortType sort;
  private final MemeEmojiStatus status;
  private final String ownerSub;
  private final Boolean mine;

  @Builder
  private GetSummarizedMemeEmojiPageRequest(
      PageRequest pageRequest, MemeEmojiSortType sort,
      String ownerSub, MemeEmojiStatus status, Boolean mine) {
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.sort = sort == null ? MemeEmojiSortType.LATEST : sort;
    this.ownerSub = ValidationAssert.trimToNull(ownerSub);
    this.status = status;
    this.mine = mine != null && mine;

    if (this.mine) {
      ValidationAssert.requireNonBlank("ownerSub", this.ownerSub);
    }
  }

  public static GetSummarizedMemeEmojiPageRequest of(
      PageRequest pageRequest, MemeEmojiSortType sort,
      String ownerSub, MemeEmojiStatus status, Boolean mine) {
    return GetSummarizedMemeEmojiPageRequest.builder()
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

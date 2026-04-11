package com.memecommerce.memeemoji.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.usecase.request.GetSummarizedMemeEmojiPageRequest;
import com.memecommerce.memeemoji.usecase.sort.MemeEmojiSortType;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetSummarizedMemeEmojiQuery {
  private final PageRequest pageRequest;
  private final MemeEmojiSortType sort;
  private final MemeEmojiStatus status;
  private final String ownerSub;
  private final boolean mine;

  @Builder
  private GetSummarizedMemeEmojiQuery(
      PageRequest pageRequest, MemeEmojiSortType sort,
      MemeEmojiStatus status, String ownerSub, boolean mine) {
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.sort = ValidationAssert.requireNonNull("sort", sort);
    this.status = status;
    this.ownerSub = ValidationAssert.trimToNull(ownerSub);
    this.mine = mine;

    if (this.mine) {
      ValidationAssert.requireNonBlank("ownerSub", this.ownerSub);
    }
  }

  public static GetSummarizedMemeEmojiQuery from(GetSummarizedMemeEmojiPageRequest request) {
    ValidationAssert.requireNonNull("request", request);

    return GetSummarizedMemeEmojiQuery.builder()
        .pageRequest(request.getPageRequest())
        .sort(request.getSort())
        .status(request.getStatus())
        .ownerSub(request.getOwnerSub())
        .mine(request.isMine())
        .build();
  }
}

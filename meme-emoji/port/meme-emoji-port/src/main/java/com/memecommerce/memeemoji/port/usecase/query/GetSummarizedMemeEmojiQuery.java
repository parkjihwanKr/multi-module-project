package com.memecommerce.memeemoji.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.memeemoji.contract.sort.MemeEmojiSortType;
import com.memecommerce.memeemoji.contract.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiFinalStage;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReviewStage;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetSummarizedMemeEmojiQuery {
  private final PageRequest pageRequest;
  private final MemeEmojiSortType sort;
  private final MemeEmojiPackStatus status;
  private final MemeEmojiReviewStage reviewStage;
  private final MemeEmojiFinalStage finalStage;
  private final String ownerSub;
  private final boolean mine;

  @Builder
  private GetSummarizedMemeEmojiQuery(
      PageRequest pageRequest, MemeEmojiSortType sort,
      MemeEmojiPackStatus status, MemeEmojiReviewStage reviewStage, MemeEmojiFinalStage finalStage,
      String ownerSub, boolean mine) {
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.sort = ValidationAssert.requireNonNull("sort", sort);
    this.status = status;
    this.reviewStage = reviewStage;
    this.finalStage = finalStage;
    this.ownerSub = ValidationAssert.trimToNull(ownerSub);
    this.mine = mine;

    MemeEmojiAssert.requireOwnerSubWhenMine(this.mine, this.ownerSub);
  }

  public static GetSummarizedMemeEmojiQuery from(GetMemeEmojiSummaryPageRequest request) {
    ValidationAssert.requireNonNull("request", request);

    return GetSummarizedMemeEmojiQuery.builder()
        .pageRequest(request.getPageRequest())
        .sort(request.getSort())
        .status(request.getStatus())
        .reviewStage(request.getReviewStage())
        .finalStage(request.getFinalStage())
        .ownerSub(request.getOwnerSub())
        .mine(request.isMine())
        .build();
  }

}

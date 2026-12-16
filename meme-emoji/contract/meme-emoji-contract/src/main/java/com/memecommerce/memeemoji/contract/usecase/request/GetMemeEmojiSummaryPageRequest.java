package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.memeemoji.contract.sort.MemeEmojiSortType;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiFinalStage;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReviewStage;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetMemeEmojiSummaryPageRequest {
  private final PageRequest pageRequest;
  private final MemeEmojiSortType sort;
  private final MemeEmojiPackStatus status;
  private final MemeEmojiReviewStage reviewStage;
  private final MemeEmojiFinalStage finalStage;
  private final String ownerSub;
  private final String requesterSub;
  private final Boolean mine;

  @Builder
  private GetMemeEmojiSummaryPageRequest(
      PageRequest pageRequest, MemeEmojiSortType sort,
      String ownerSub, String requesterSub, String status, String reviewStage, String finalStage,
      Boolean mine) {
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.sort = sort == null ? MemeEmojiSortType.LATEST : sort;
    this.ownerSub = ValidationAssert.trimToNull(ownerSub);
    this.requesterSub = ValidationAssert.trimToNull(requesterSub);
    this.status = MemeEmojiPackStatus.fromCode(status);
    this.reviewStage = MemeEmojiReviewStage.fromCode(reviewStage);
    this.finalStage = MemeEmojiFinalStage.fromCode(finalStage);
    if ((this.status != null && this.reviewStage != null)
        || (this.status != null && this.finalStage != null)
        || (this.reviewStage != null && this.finalStage != null)) {
      throw new IllegalArgumentException("status, reviewStage, finalStage는 하나만 지정할 수 있습니다.");
    }
    if (this.finalStage != null && this.requesterSub == null) {
      throw new IllegalArgumentException("finalStage 조회에는 로그인 사용자 정보가 필요합니다.");
    }
    this.mine = mine != null && mine;
    // MemeEmojiAssert.requireOwnerSubWhenMine(this.mine, this.ownerSub);
  }

  public static GetMemeEmojiSummaryPageRequest of(
      PageRequest pageRequest, MemeEmojiSortType sort,
      String ownerSub, String requesterSub, String status, String reviewStage, String finalStage,
      Boolean mine) {
    return GetMemeEmojiSummaryPageRequest.builder()
        .pageRequest(pageRequest)
        .sort(sort)
        .ownerSub(ownerSub)
        .requesterSub(requesterSub)
        .status(status)
        .reviewStage(reviewStage)
        .finalStage(finalStage)
        .mine(mine)
        .build();
  }

  public boolean isMine() {
    return Boolean.TRUE.equals(mine);
  }

  public static GetMemeEmojiSummaryPageRequest of(
      PageRequest pageRequest, MemeEmojiSortType sort,
      String ownerSub, String status, Boolean mine) {
    return of(pageRequest, sort, ownerSub, null, status, null, null, mine);
  }
}

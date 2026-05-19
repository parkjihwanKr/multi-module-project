package com.memecommerce.reaction.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.reaction.port.usecase.sort.ReactionPageSort;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPostReactionSummaryListQuery {
  private static final int DEFAULT_LIMIT = 10;
  private static final int MIN_LIMIT = 1;
  private static final int MAX_LIMIT = 20;

  private final String postId;
  private final ReactionPageSort sort;
  private final int limit;

  @Builder
  private GetPostReactionSummaryListQuery(
      String postId, ReactionPageSort sort, int limit) {

    // 1) Post 식별 값 검증
    this.postId = ValidationAssert.requireNonBlank("postId", postId);

    // 2) 리액션 필터/정렬 기준 보정
    this.sort = sort == null ? ReactionPageSort.MOST_USED : sort;

    // 3) 초기 노출 개수 보정
    this.limit = clampLimit(limit);
  }

  public static GetPostReactionSummaryListQuery of(
      String postId, ReactionPageSort sort, int limit) {
    return GetPostReactionSummaryListQuery.builder()
        .postId(postId)
        .sort(sort)
        .limit(limit)
        .build();
  }

  public static GetPostReactionSummaryListQuery topUsed(String postId, int limit) {
    return GetPostReactionSummaryListQuery.of(
        postId,
        ReactionPageSort.MOST_USED,
        limit);
  }

  private static int clampLimit(int limit) {
    if (limit <= 0) {
      return DEFAULT_LIMIT;
    }
    return Math.max(MIN_LIMIT, Math.min(limit, MAX_LIMIT));
  }
}
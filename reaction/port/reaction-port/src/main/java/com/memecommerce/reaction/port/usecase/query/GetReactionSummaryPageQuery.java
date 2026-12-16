package com.memecommerce.reaction.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.port.usecase.request.GetReactionSummaryPageRequest;
import com.memecommerce.reaction.port.usecase.sort.ReactionPageSort;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetReactionSummaryPageQuery {
  private final ReactionTargetType targetType;
  private final String targetId;
  private final ReactionEmojiType emojiType;
  private final ReactionPageSort sort;
  private final PageRequest pageRequest;
  private final String viewerSub;

  @Builder
  private GetReactionSummaryPageQuery(
      ReactionTargetType targetType,
      String targetId,
      ReactionEmojiType emojiType,
      ReactionPageSort sort,
      PageRequest pageRequest, String viewerSub) {
    this.viewerSub = viewerSub;

    // 1) target 식별 값 검증
    this.targetType = ValidationAssert.requireNonNull("targetType", targetType);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);

    // 2) 리액션 요약 필터/정렬 값 검증
    this.emojiType = ValidationAssert.requireNonNull("emojiType", emojiType);
    this.sort = ValidationAssert.requireNonNull("sort", sort);

    // 3) 페이지 요청 객체 검증
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
  }

  public static GetReactionSummaryPageQuery of(
      ReactionTargetType targetType,
      String targetId,
      ReactionEmojiType emojiType,
      ReactionPageSort sort,
      PageRequest pageRequest) {
    return GetReactionSummaryPageQuery.builder()
        .targetType(targetType)
        .targetId(targetId)
        .emojiType(emojiType)
        .sort(sort)
        .pageRequest(pageRequest)
        .build();
  }

  public static GetReactionSummaryPageQuery from(GetReactionSummaryPageRequest request) {
    return GetReactionSummaryPageQuery.builder()
        .targetType(request.getTargetType())
        .targetId(request.getTargetId())
        .emojiType(request.getEmojiType())
        .sort(request.getSort())
        .pageRequest(request.getPageRequest())
        .viewerSub(request.getViewerSub())
        .build();
  }
}
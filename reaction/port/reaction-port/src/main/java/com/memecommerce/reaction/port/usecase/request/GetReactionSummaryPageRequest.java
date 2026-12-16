package com.memecommerce.reaction.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import com.memecommerce.reaction.port.usecase.sort.ReactionPageSort;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetReactionSummaryPageRequest {
  private final ReactionTargetType targetType;
  private final String targetId;
  private final ReactionEmojiType emojiType;
  private final ReactionPageSort sort;
  private final PageRequest pageRequest;
  private final String viewerSub;

  @Builder
  private GetReactionSummaryPageRequest(
      ReactionTargetType targetType, String targetId, ReactionEmojiType emojiType,
      ReactionPageSort sort, PageRequest pageRequest, String viewerSub) {

    // 1) target 식별 값 검증
    ValidationAssert.requireNonNull("targetType", targetType);
    this.targetType = targetType;
    this.viewerSub = viewerSub;

    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);

    // 2) 리액션 요약 필터/정렬 값 검증
    ValidationAssert.requireNonNull("emojiType", emojiType);
    this.emojiType = emojiType;

    ValidationAssert.requireNonBlank("sort", sort.getCode());
    this.sort = sort;

    // 3) 페이지 요청 객체 검증
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
  }

  public static GetReactionSummaryPageRequest of(
      ReactionTargetType targetType, String targetId, ReactionEmojiType emojiType,
      ReactionPageSort sort, PageRequest pageRequest) {
    return GetReactionSummaryPageRequest.builder()
        .targetType(targetType)
        .targetId(targetId)
        .emojiType(emojiType)
        .sort(sort)
        .pageRequest(pageRequest)
        .build();
  }
}
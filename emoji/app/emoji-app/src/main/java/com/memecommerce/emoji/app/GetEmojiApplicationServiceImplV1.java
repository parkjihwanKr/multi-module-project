package com.memecommerce.emoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.emoji.app.policy.EmojiPolicies;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.port.app.GetEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.emoji.port.usecase.query.GetEmojiSummaryQuery;
import com.memecommerce.emoji.port.usecase.request.GetEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.GetEmojiPackSummaryPageRequest;
import com.memecommerce.emoji.port.usecase.response.GetEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.response.GetSummarizedEmojiPackResponse;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetEmojiApplicationServiceImplV1 implements GetEmojiApplicationServiceV1 {
  private static final String METRIC_TARGET_TYPE = "EMOJI_PACK";

  private final EmojiPolicies policies;
  private final EmojiQueryServiceV1 emojiQueryService;
  private final CommerceMetricCommandOutboundPortV1 commerceMetricCommandOutboundPort;

  @Override
  public GetEmojiPackResponse get(GetEmojiPackRequest request) {
    // 1) 이모지 조회
    EmojiPack emojiPack = emojiQueryService.getById(request.getId());

    // 2) 이모지 조회 검증
    policies.validateGet(emojiPack, request.getSub(), request.getRole());

    // 3) 반환
    long viewCount = 0L;
    if (EmojiPackStatus.ON_SALE.equals(emojiPack.getStatus())) {
      try {
        viewCount = commerceMetricCommandOutboundPort.incrementViewCount(
            METRIC_TARGET_TYPE, emojiPack.getId());
      } catch (RuntimeException exception) {
        // 조회수 집계 실패는 상세 이모지 조회를 실패시키지 않는다.
        viewCount = 0L;
      }
    }
    return GetEmojiPackResponse.from(emojiPack, viewCount);
  }

  @Override
  public PageResult<GetSummarizedEmojiPackResponse> getSummaryPage(
      GetEmojiPackSummaryPageRequest request) {
    // 1) 요약된 이모지 리스트 조회
    PageResult<GetSummarizedEmojiResult> summarizedEmojiResult
        = emojiQueryService.getSummaryPage(GetEmojiSummaryQuery.from(request));

    // 2) Result -> Response 변환
    List<GetSummarizedEmojiPackResponse> summarizedEmojiResponses =
        summarizedEmojiResult.getItems().stream()
            .map(GetSummarizedEmojiPackResponse::from)
            .toList();

    // 3) 페이지 반환
    return PageResult.of(
        summarizedEmojiResponses,
        summarizedEmojiResult.getNextCursor(),
        summarizedEmojiResult.isHasMore());
  }
}

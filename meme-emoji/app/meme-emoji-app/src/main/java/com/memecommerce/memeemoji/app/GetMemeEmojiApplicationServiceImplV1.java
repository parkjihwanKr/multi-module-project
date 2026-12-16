package com.memecommerce.memeemoji.app;

import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiTargetSnapshot;
import com.memecommerce.memeemoji.contract.app.GetMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.contract.usecase.request.GetMemeEmojiSummaryPageRequest;
import com.memecommerce.memeemoji.contract.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.memeemoji.contract.usecase.response.GetMemeEmojiSummaryResponse;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.port.usecase.result.GetSummarizedMemeEmojiResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetMemeEmojiApplicationServiceImplV1 implements GetMemeEmojiApplicationServiceV1 {
  private static final String METRIC_TARGET_TYPE = "MEME_EMOJI";

  // 내부 BC
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiPolicies policies;

  // 외부 BC
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final CommerceMetricCommandOutboundPortV1 commerceMetricCommandOutboundPort;

  @Override
  public GetMemeEmojiResponse get(GetMemeEmojiRequest request) {
    // 1) 대상 meme-emoji 를 먼저 조회
    MemeEmojiTargetSnapshot memeEmojiTargetSnapshot = getTargetSnapshot(request.getId());
    MemeEmojiPack memeEmojiPack = memeEmojiTargetSnapshot.getMemeEmojiPack();

    // 2) 요청자의 역할 정보를 해석
    String sub = request.getSub();
    boolean isAdmin = false;
    boolean isSeller = false;
    boolean isIllustrator = false;

    if (sub != null && !sub.isBlank()) {
      UserIdentitySnapshot userIdentitySnapshot = userQueryOutboundPort.getIdentitySnapshot(sub);
      isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(userIdentitySnapshot.getRole());
      isSeller = MemeEmojiRoleAuthorities.SELLER.equals(userIdentitySnapshot.getRole());
      isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(userIdentitySnapshot.getRole());
      sub = userIdentitySnapshot.getSub();
    }

    // 3) 조회 정책 기준으로 상세 조회 가능 여부를 검증
    policies.get().validateCanGet(isAdmin, isSeller, isIllustrator, sub, memeEmojiPack);

    // 5) 최종 상세 응답을 반환
    commerceMetricCommandOutboundPort.incrementViewCount(METRIC_TARGET_TYPE, memeEmojiPack.getId());
    String ownerNickname = memeEmojiPack.getOwnerNickname();
    if (ownerNickname == null || ownerNickname.isBlank()) {
      ownerNickname = userQueryOutboundPort.getNickname(memeEmojiPack.getOwnerSub());
    }
    return GetMemeEmojiResponse.from(
        memeEmojiPack, memeEmojiTargetSnapshot.getMemeSnapshot().getName(),
        memeEmojiTargetSnapshot.getEmojiPackSnapshot().getName(), ownerNickname);
  }

  @Override
  public PageResult<GetMemeEmojiSummaryResponse> getSummaryPage(
      GetMemeEmojiSummaryPageRequest request) {
    // 1) 최종 심사 목록은 관리자 또는 해당 밈모지 요청자만 조회한다.
    GetSummarizedMemeEmojiQuery query = GetSummarizedMemeEmojiQuery.from(request);
    if (request.getFinalStage() != null) {
      UserIdentitySnapshot identity =
          userQueryOutboundPort.getIdentitySnapshot(request.getRequesterSub());
      boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
      if (!isAdmin) {
        query = GetSummarizedMemeEmojiQuery.builder()
            .pageRequest(request.getPageRequest())
            .sort(request.getSort())
            .status(request.getStatus())
            .reviewStage(request.getReviewStage())
            .finalStage(request.getFinalStage())
            .ownerSub(identity.getSub())
            .mine(true)
            .build();
      }
    }

    // 2) 요약 페이지 결과를 조회
    PageResult<GetSummarizedMemeEmojiResult> pageResult =
        memeEmojiQueryService.getSummaries(query);

    // 3) 조회 결과를 응답 모델로 매핑해 반환
    return pageResult.mapItems(result ->
        GetMemeEmojiSummaryResponse.of(
            result.getId(),
            result.getMemeId(),
            result.getEmojiId(),
            result.getName(),
            result.getDescription(),
            result.getStatus().getCode(),
            result.getCreatedAt()));
  }

  private MemeEmojiTargetSnapshot getTargetSnapshot(String id) {
    MemeEmojiPack memeEmojiPack = memeEmojiQueryService.getById(id);
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(memeEmojiPack.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getSnapshotById(memeEmojiPack.getEmojiId());

    return MemeEmojiTargetSnapshot.of(memeSnapshot, emojiPackSnapshot, memeEmojiPack);
  }
}

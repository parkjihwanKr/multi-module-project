package com.memecommerce.memeemoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetSummarizedMemeEmojiPageRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.CreateMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.GetSummarizedMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.RejectMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.result.GetSummarizedMemeEmojiResult;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiApplicationServiceImplV1 implements MemeEmojiApplicationServiceV1{

  // 같은 도메인
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiPolicies policies;

  // 외부 BC
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request) {
    // 1) 유저 검증
    UserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 밈, 이모지 조회
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(request.getMemeId());
    EmojiSnapshot emojiSnapshot = emojiQueryOutboundPort.getById(request.getEmojiId());

    // 3) 밈모지 생성
    CreateMemeEmojiDraftCommand command = CreateMemeEmojiDraftCommand.of(
        userIdentitySnapshot.getSub(), memeSnapshot.getId(), emojiSnapshot.getId(),
        request.getName(), request.getDescription(), request.getDetails());
    MemeEmoji memeEmoji = memeEmojiCommandService.create(command);

    // 4) 응답 반환
    return CreateMemeEmojiDraftResponse.from(memeEmoji);
  }

  @Override
  public ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request) {
    // 1) 밈모지 신분/상태 검증
    MemeEmoji before = getValidMemeEmoji(request.getSub(), request.getId());

    // 2) 밈모지 승인 요청
    MemeEmoji after = memeEmojiCommandService.approve(before.getId());

    // 3) 최종 반환
    return ApproveMemeEmojiDraftResponse.from(after);
  }

  @Override
  public RejectMemeEmojiDraftResponse rejectDraft(RejectMemeEmojiDraftRequest request) {
    // 1) 밈모지 신분/상태 검증 및 반환
    MemeEmoji before = getValidMemeEmoji(request.getSub(), request.getId());

    // 2) 밈모지 거절 요청
    MemeEmoji after = memeEmojiCommandService.reject(
        RejectMemeEmojiDraftCommand.of(before.getId(), request.getReason()));

    // 3) 최종 반환
    return RejectMemeEmojiDraftResponse.from(after);
  }

  @Override
  public CreateMemeEmojiResponse create(CreateMemeEmojiRequest request) {

    return null;
  }
  @Override
  public GetMemeEmojiResponse get(GetMemeEmojiRequest request) {
    // 1) 밈 이모지 조회
    MemeEmoji memeEmoji = memeEmojiQueryService.getById(request.getId());

    // 2) 사용자 권한별 조회 가능 여부 검증
    String sub = request.getSub();
    boolean isAdmin = false;
    boolean isSeller = false;

    if (sub != null && !sub.isBlank()) {
      UserIdentitySnapshot userIdentitySnapshot = userQueryOutboundPort.getIdentitySnapshot(sub);
      isAdmin = "ADMIN".equals(userIdentitySnapshot.getRole());
      isSeller = "SELLER".equals(userIdentitySnapshot.getRole());
    }

    policies.get().validateCanGet(isAdmin, isSeller, sub, memeEmoji);

    // 3) 밈/이모지 조회
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(memeEmoji.getMemeId());
    EmojiSnapshot emojiSnapshot = emojiQueryOutboundPort.getById(memeEmoji.getEmojiId());

    // 4) 조회 응답 반환
    return GetMemeEmojiResponse.from(
        memeEmoji, memeSnapshot.getName(), emojiSnapshot.getName());
  }

  @Override
  public PageResult<GetSummarizedMemeEmojiResponse> getSummarized(
      GetSummarizedMemeEmojiPageRequest request) {

    // 1) 요약 조회 Query 생성
    GetSummarizedMemeEmojiQuery query = GetSummarizedMemeEmojiQuery.from(request);

    // 2) 요약 조회
    PageResult<GetSummarizedMemeEmojiResult> pageResult =
        memeEmojiQueryService.getSummaries(query);

    // 3) Result -> Response 변환
    return pageResult.mapItems(GetSummarizedMemeEmojiResponse::from);
  }


  private MemeEmoji getValidMemeEmoji(String sub, String id){
    // 1) 밈모지 승인이 가능한 신원인지?
    userQueryOutboundPort.validAdminRole(sub);

    // 2) 밈모지 조회 및 PENDING 상태 검증
    MemeEmoji before = memeEmojiQueryService.getById(id);
    if (!before.getStatus().equals(MemeEmojiStatus.PENDING))
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);

    // 3) 밈/이모지 조회
    memeQueryOutboundPort.getById(before.getMemeId());
    emojiQueryOutboundPort.getById(before.getEmojiId());

    // 4) 반환
    return before;
  }
}

package com.memecommerce.memeemoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.memeemoji.CreateMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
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
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiApplicationServiceImplV1 implements MemeEmojiApplicationServiceV1 {

  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiPolicies policies;

  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;

  @Override
  public CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request) {
    // 1) 요청자 식별
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 연관 밈/이모지 존재 여부 확인
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(request.getMemeId());
    EmojiSnapshot emojiSnapshot = emojiQueryOutboundPort.getById(request.getEmojiId());

    // 3) draft 생성 command 구성 및 생성
    CreateMemeEmojiDraftCommand command = CreateMemeEmojiDraftCommand.of(
        userIdentitySnapshot.getSub(),
        memeSnapshot.getId(),
        emojiSnapshot.getId(),
        request.getName(),
        request.getDescription(),
        request.getDetails());
    MemeEmoji memeEmoji = memeEmojiCommandService.createDraft(command);

    // 4) 응답 반환
    return CreateMemeEmojiDraftResponse.from(memeEmoji);
  }

  @Override
  public ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request) {
    // 1) 승인 가능한 draft 검증
    MemeEmoji before = getValidMemeEmoji(request.getSub(), request.getId());

    // 2) 승인 처리
    MemeEmoji after = memeEmojiCommandService.approve(before.getId());

    // 3) 응답 반환
    return ApproveMemeEmojiDraftResponse.from(after);
  }

  @Override
  public RejectMemeEmojiDraftResponse rejectDraft(RejectMemeEmojiDraftRequest request) {
    // 1) 거절 가능한 draft 검증
    MemeEmoji before = getValidMemeEmoji(request.getSub(), request.getId());

    // 2) 거절 처리
    MemeEmoji after = memeEmojiCommandService.reject(
        RejectMemeEmojiDraftCommand.of(before.getId(), request.getReason()));

    // 3) 응답 반환
    return RejectMemeEmojiDraftResponse.from(after);
  }

  @Override
  public CreateMemeEmojiResponse create(CreateMemeEmojiRequest request) {
    // 1) 파일 처리에 필요한 사용자 정보 확인
    userQueryOutboundPort.getUserFileIdentitySnapshot(request.getSub());

    // 2) 기존 draft 조회 및 소유자/삭제 여부 검증
    MemeEmoji before = memeEmojiQueryService.getById(request.getId());
    if (!request.getSub().equals(before.getOwnerSub()))
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    if (before.getIsDeleted())
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ALREADY_DELETED_ITEM);

    // 3) 연결된 밈/이모지 존재 여부 확인
    memeQueryOutboundPort.getById(before.getMemeId());
    emojiQueryOutboundPort.getById(before.getEmojiId());

    // 4) 업로드된 이미지 메타를 file BC에 저장
    List<FileSnapshot> fileSnapshots = fileOutboundPort.createMemeEmojiFile(
        CreateMemeEmojiImageCommand.of(
            request.getSub(),
            request.getId(),
            request.getImageRequests().stream()
                .map(imageRequest -> CreateMemeEmojiImageCommand.FileItem.of(
                    imageRequest.getSize(),
                    imageRequest.getMimeType(),
                    imageRequest.getFileKey(),
                    imageRequest.getOriginalFilename(),
                    imageRequest.getIsPrimary()))
                .toList()));

    // 5) 최초 생성된 draft를 최종 생성 상태로 갱신
    MemeEmoji created = memeEmojiCommandService.create(
        CreateMemeEmojiCommand.of(request.getId(), request.getSub()));

    // 6) 파일 응답을 포함한 최종 응답 반환
    return CreateMemeEmojiResponse.from(
        created,
        fileSnapshots.stream()
            .map(MemeEmojiApplicationServiceImplV1::toImageFileResponse)
            .toList());
  }

  @Override
  public GetMemeEmojiResponse get(GetMemeEmojiRequest request) {
    // 1) 밈모지 조회
    MemeEmoji memeEmoji = memeEmojiQueryService.getById(request.getId());

    // 2) 요청자 권한 해석
    String sub = request.getSub();
    boolean isAdmin = false;
    boolean isSeller = false;

    if (sub != null && !sub.isBlank()) {
      UserIdentitySnapshot userIdentitySnapshot = userQueryOutboundPort.getIdentitySnapshot(sub);
      isAdmin = "ADMIN".equals(userIdentitySnapshot.getRole());
      isSeller = "SELLER".equals(userIdentitySnapshot.getRole());
    }

    // 3) 조회 가능 여부 검증
    policies.get().validateCanGet(isAdmin, isSeller, sub, memeEmoji);

    // 4) 연관 밈/이모지 조회
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(memeEmoji.getMemeId());
    EmojiSnapshot emojiSnapshot = emojiQueryOutboundPort.getById(memeEmoji.getEmojiId());

    // 5) 응답 반환
    return GetMemeEmojiResponse.from(
        memeEmoji, memeSnapshot.getName(), emojiSnapshot.getName());
  }

  @Override
  public PageResult<GetSummarizedMemeEmojiResponse> getSummarized(
      GetSummarizedMemeEmojiPageRequest request) {
    // 1) 요약 조회 query 구성
    GetSummarizedMemeEmojiQuery query = GetSummarizedMemeEmojiQuery.from(request);

    // 2) 요약 페이지 조회
    PageResult<GetSummarizedMemeEmojiResult> pageResult =
        memeEmojiQueryService.getSummaries(query);

    // 3) 응답 매핑
    return pageResult.mapItems(GetSummarizedMemeEmojiResponse::from);
  }

  private MemeEmoji getValidMemeEmoji(String sub, String id) {
    // 1) 관리자 권한 검증
    userQueryOutboundPort.validAdminRole(sub);

    // 2) draft 상태의 밈모지 조회
    MemeEmoji before = memeEmojiQueryService.getById(id);
    if (!before.getStatus().equals(MemeEmojiStatus.PENDING)) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNAUTHORIZED);
    }

    // 3) 연결된 밈/이모지 존재 여부 확인
    memeQueryOutboundPort.getById(before.getMemeId());
    emojiQueryOutboundPort.getById(before.getEmojiId());

    // 4) 반환
    return before;
  }

  private static CreateMemeEmojiResponse.ImageFileResponse toImageFileResponse(
      FileSnapshot fileSnapshot) {
    // 1) file BC 응답을 meme-emoji 응답 모델로 변환
    return CreateMemeEmojiResponse.ImageFileResponse.of(
        fileSnapshot.getId(),
        fileSnapshot.getBucket(),
        fileSnapshot.getKey(),
        fileSnapshot.getContentType(),
        fileSnapshot.getCreatedAt(),
        fileSnapshot.getSize());
  }
}

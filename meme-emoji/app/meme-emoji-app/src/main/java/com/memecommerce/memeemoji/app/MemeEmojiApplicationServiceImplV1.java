package com.memecommerce.memeemoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.memeemoji.CreateMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.command.memeemoji.PatchMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.CreateMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.DeleteMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.GetSummarizedMemeEmojiPageRequest;
import com.memecommerce.memeemoji.usecase.request.PatchMemeEmojiRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.CreateMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.GetSummarizedMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.PatchMemeEmojiResponse;
import com.memecommerce.memeemoji.usecase.response.RejectMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.RejectMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.usecase.result.GetSummarizedMemeEmojiResult;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiApplicationServiceImplV1 implements MemeEmojiApplicationServiceV1 {
  // 내부 BC: meme-emoji 내부 흐름을 직접 처리하는 query/command/policy 의존성
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiPolicies policies;

  // 외부 BC: 다른 BC와 연동하기 위한 outbound port 의존성
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;

  @Override
  public CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request) {
    // 1) 요청 사용자의 신원 정보를 먼저 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) draft 생성 정책 기준으로 ADMIN 권한 제외 여부를 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(userIdentitySnapshot.getRole());
    policies.createDraft().validateCanCreateDraft(isAdmin);

    // 3) 연결된 meme/emoji가 실제로 존재하는지 확인
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(request.getMemeId());
    EmojiSnapshot emojiSnapshot = emojiQueryOutboundPort.getById(request.getEmojiId());

    // 4) emoji 소유자의 닉네임을 조회해서 illustrator 담당자 이름을 확보
    String emojiIllustrator = userQueryOutboundPort.getNickname(emojiSnapshot.getOwnerSub());

    // 5) draft 생성 command를 만들고 실제 draft를 생성
    CreateMemeEmojiDraftCommand command = CreateMemeEmojiDraftCommand.of(
        userIdentitySnapshot.getSub(),
        memeSnapshot.getId(),
        emojiSnapshot.getId(),
        emojiIllustrator,
        request.getName(),
        request.getDescription(),
        request.getDetails());
    MemeEmoji memeEmoji = memeEmojiCommandService.createDraft(command);

    // 6) 생성 결과를 응답 모델로 변환해서 반환
    return CreateMemeEmojiDraftResponse.from(memeEmoji);
  }

  @Override
  public ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request) {
    // 1) 요청 사용자의 신원과 승인 대상 엔티티를 먼저 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmoji before = getValidMemeEmoji(request.getId());

    // 2) draft 승인 정책 기준으로 역할과 현재 승인/거절 이력을 함께 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(identity.getRole());
    policies.approveDraft().validateCanApproveDraft(isAdmin, isIllustrator, before);

    // 3) 이번 승인 주체와 기존 승인 이력을 기준으로 다음 상태를 계산
    MemeEmojiApprovalActor actor = resolveDraftApprovalActor(isAdmin, isIllustrator);
    MemeEmojiStatus nextStatus = resolveDraftApproveStatus(actor, before);

    // 4) 승인 주체와 이전 상태를 함께 command에 담아 원자적으로 갱신
    MemeEmoji after = memeEmojiCommandService.approveDraft(
        ApproveMemeEmojiDraftCommand.of(before.getId(), actor, before.getStatus(), nextStatus));

    // 5) 승인 결과를 응답 모델로 변환해서 반환
    return ApproveMemeEmojiDraftResponse.from(after);
  }

  @Override
  public RejectMemeEmojiDraftResponse rejectDraft(RejectMemeEmojiDraftRequest request) {
    // 1) 요청 사용자의 신원과 반려 대상 엔티티를 먼저 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmoji before = getValidMemeEmoji(request.getId());

    // 2) draft 반려 정책 기준으로 역할과 현재 승인/거절 이력을 함께 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(identity.getRole());
    policies.rejectDraft().validateCanRejectDraft(isAdmin, isIllustrator, before);

    // 3) 반려 주체를 command에 담아 이후 승인으로 뒤집히지 않게 처리
    MemeEmojiApprovalActor actor = resolveDraftApprovalActor(isAdmin, isIllustrator);
    MemeEmoji after = memeEmojiCommandService.rejectDraft(
        RejectMemeEmojiDraftCommand.of(before.getId(), actor, before.getStatus(), request.getReason()));

    // 4) 반려 결과를 응답 모델로 변환해서 반환
    return RejectMemeEmojiDraftResponse.from(after);
  }

  @Override
  public CreateMemeEmojiResponse create(CreateMemeEmojiRequest request) {
    // 1) 요청 사용자의 신원과 파일 처리용 사용자 정보를 먼저 확인
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    userQueryOutboundPort.getUserFileIdentitySnapshot(userIdentitySnapshot.getSub());

    // 2) 기존 meme-emoji를 조회하고 생성 정책 기준으로 역할/소유권/삭제 여부/상태를 검증
    MemeEmoji before = getValidMemeEmoji(request.getId());
    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(userIdentitySnapshot.getRole());
    boolean isOwner = userIdentitySnapshot.getSub().equals(before.getOwnerSub());
    boolean isDeleted = before.getIsDeleted();
    policies.create().validateCanCreate(isIllustrator, isOwner, isDeleted, before.getStatus());

    // 3) 연결된 meme/emoji가 실제로 존재하는지 다시 확인
    memeQueryOutboundPort.getById(before.getMemeId());
    emojiQueryOutboundPort.getById(before.getEmojiId());

    // 4) 업로드한 이미지 메타를 file BC에 전달해서 저장
    List<FileSnapshot> fileSnapshots = fileOutboundPort.createMemeEmojiFile(
        CreateMemeEmojiImageCommand.of(
            userIdentitySnapshot.getSub(),
            request.getId(),
            request.getImageRequests().stream()
                .map(imageRequest -> CreateMemeEmojiImageCommand.FileItem.of(
                    imageRequest.getSize(),
                    imageRequest.getMimeType(),
                    imageRequest.getFileKey(),
                    imageRequest.getOriginalFilename(),
                    imageRequest.getIsPrimary()))
                .toList()));

    // 5) draft 승인 완료 상태를 final 승인 대기 상태로 넘기기 위해 create command를 실행
    MemeEmoji created = memeEmojiCommandService.create(
        CreateMemeEmojiCommand.of(request.getId(), userIdentitySnapshot.getSub(), before.getStatus()));

    // 6) 파일 응답까지 포함해서 최종 응답을 반환
    return CreateMemeEmojiResponse.from(
        created,
        fileSnapshots.stream()
            .map(fileSnapshot -> CreateMemeEmojiResponse.ImageFileResponse.of(
                fileSnapshot.getId(),
                fileSnapshot.getBucket(),
                fileSnapshot.getKey(),
                fileSnapshot.getContentType(),
                fileSnapshot.getCreatedAt(),
                fileSnapshot.getSize()))
            .toList());
  }

  @Override
  public ApproveMemeEmojiFinalResponse approveFinal(ApproveMemeEmojiFinalRequest request) {
    // 1) 요청 사용자의 신원과 최종 승인 대상 엔티티를 먼저 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmoji before = getValidMemeEmoji(request.getId());

    // 2) final 승인 정책 기준으로 역할과 현재 승인/거절 이력을 함께 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isOwner = identity.getSub().equals(before.getOwnerSub());
    policies.approveFinal().validateCanApproveFinal(isAdmin, isOwner, before);

    // 3) 이번 승인 주체와 기존 승인 이력을 기준으로 다음 상태를 계산
    MemeEmojiApprovalActor actor = resolveFinalApprovalActor(isAdmin, isOwner);
    MemeEmojiStatus nextStatus = resolveFinalApproveStatus(actor, before);

    // 4) 승인 주체와 이전 상태를 함께 command에 담아 원자적으로 갱신
    MemeEmoji after = memeEmojiCommandService.approveFinal(
        ApproveMemeEmojiFinalCommand.of(before.getId(), actor, before.getStatus(), nextStatus));

    // 5) 승인 결과를 응답 모델로 변환해서 반환
    return ApproveMemeEmojiFinalResponse.from(after);
  }

  @Override
  public RejectMemeEmojiFinalResponse rejectFinal(RejectMemeEmojiFinalRequest request) {
    // 1) 요청 사용자의 신원과 최종 반려 대상 엔티티를 먼저 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmoji before = getValidMemeEmoji(request.getId());

    // 2) final 반려 정책 기준으로 역할과 현재 승인/거절 이력을 함께 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isOwner = identity.getSub().equals(before.getOwnerSub());
    policies.rejectFinal().validateCanRejectFinal(isAdmin, isOwner, before);

    // 3) 반려 주체를 command에 담아 이후 승인으로 뒤집히지 않게 처리
    MemeEmojiApprovalActor actor = resolveFinalApprovalActor(isAdmin, isOwner);
    MemeEmoji after = memeEmojiCommandService.rejectFinal(
        RejectMemeEmojiFinalCommand.of(before.getId(), actor, before.getStatus(), request.getReason()));

    // 4) 반려 결과를 응답 모델로 변환해서 반환
    return RejectMemeEmojiFinalResponse.from(after);
  }

  @Override
  public PatchMemeEmojiResponse patch(PatchMemeEmojiRequest request) {
    // 1) 요청 사용자의 신원과 수정 대상 엔티티를 먼저 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmoji before = getValidMemeEmoji(request.getId());

    // 2) patch 정책 기준으로 소유권/삭제 여부/상태를 검증
    boolean isOwner = userIdentitySnapshot.getSub().equals(before.getOwnerSub());
    boolean isDeleted = before.getIsDeleted();
    MemeEmojiStatus status = before.getStatus();
    policies.patch().validateCanPatch(isOwner, isDeleted, status);

    // 3) 기존 meme-emoji 이미지 파일을 요청 기준으로 교체
    fileOutboundPort.replaceMemeEmojiFile(
        PatchMemeEmojiImageCommand.of(
            userIdentitySnapshot.getSub(),
            request.getId(),
            request.getImageRequests().stream()
                .map(imageRequest -> PatchMemeEmojiImageCommand.FileItem.of(
                    imageRequest.getSize(),
                    imageRequest.getMimeType(),
                    imageRequest.getFileKey(),
                    imageRequest.getOriginalFilename(),
                    imageRequest.getIsPrimary()))
                .toList()));

    // 4) patch command를 실행해서 수정 내용과 상태를 다시 PENDING으로 반영
    MemeEmoji patched = memeEmojiCommandService.patch(
        PatchMemeEmojiCommand.of(
            request.getId(),
            userIdentitySnapshot.getSub(),
            request.getName(),
            request.getDescription(),
            request.getDetails()));

    // 5) 수정 결과를 응답 모델로 변환해서 반환
    return PatchMemeEmojiResponse.from(patched);
  }

  @Override
  public GetMemeEmojiResponse get(GetMemeEmojiRequest request) {
    // 1) 대상 meme-emoji를 먼저 조회
    MemeEmoji memeEmoji = getValidMemeEmoji(request.getId());

    // 2) 요청자의 역할 정보를 해석
    String sub = request.getSub();
    boolean isAdmin = false;
    boolean isSeller = false;

    if (sub != null && !sub.isBlank()) {
      UserIdentitySnapshot userIdentitySnapshot = userQueryOutboundPort.getIdentitySnapshot(sub);
      isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(userIdentitySnapshot.getRole());
      isSeller = MemeEmojiRoleAuthorities.SELLER.equals(userIdentitySnapshot.getRole());
      sub = userIdentitySnapshot.getSub();
    }

    // 3) 조회 정책 기준으로 상세 조회 가능 여부를 검증
    policies.get().validateCanGet(isAdmin, isSeller, sub, memeEmoji);

    // 4) 연결된 meme/emoji 이름 정보를 추가 조회
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(memeEmoji.getMemeId());
    EmojiSnapshot emojiSnapshot = emojiQueryOutboundPort.getById(memeEmoji.getEmojiId());

    // 5) 최종 상세 응답을 반환
    return GetMemeEmojiResponse.from(memeEmoji, memeSnapshot.getName(), emojiSnapshot.getName());
  }

  @Override
  public PageResult<GetSummarizedMemeEmojiResponse> getSummarized(
      GetSummarizedMemeEmojiPageRequest request) {
    // 1) 요약 조회용 query를 먼저 구성
    GetSummarizedMemeEmojiQuery query = GetSummarizedMemeEmojiQuery.from(request);

    // 2) 요약 페이지 결과를 조회
    PageResult<GetSummarizedMemeEmojiResult> pageResult =
        memeEmojiQueryService.getSummaries(query);

    // 3) 조회 결과를 응답 모델로 매핑해서 반환
    return pageResult.mapItems(GetSummarizedMemeEmojiResponse::from);
  }

  private MemeEmoji getValidMemeEmoji(String id) {
    // 1) 대상 meme-emoji를 먼저 조회
    MemeEmoji before = memeEmojiQueryService.getById(id);

    // 2) 연결된 meme/emoji가 사전에 존재하는지 확인
    memeQueryOutboundPort.getById(before.getMemeId());
    emojiQueryOutboundPort.getById(before.getEmojiId());

    // 3) 검증이 끝난 엔티티를 그대로 반환
    return before;
  }

  @Override
  public void softDeleteOrRestore(DeleteMemeEmojiRequest request) {
    // 0) 상수화
    final String sub = request.getSub();
    final String id = request.getId();
    final boolean flag = request.isDeleted();

    // 1) 사용자 확인
    userQueryOutboundPort.getIdentitySnapshot(sub);

    // 2) 밈모지 조회
    MemeEmoji memeEmoji = memeEmojiQueryService.getById(id);

    // 3) 삭제 정책 확인
    boolean isOwner = memeEmoji.getOwnerSub().equals(sub);
    boolean allowDeleted = memeEmoji.getIsDeleted() != flag;
    policies.softDelete().validateCanSoftDelete(isOwner, allowDeleted);

    // 4) 밈모지 소프트 딜리트
    DeleteMemeEmojiCommand command = DeleteMemeEmojiCommand.of(id, flag);
    if (flag) {
      memeEmojiCommandService.softDelete(command);
    } else {
      memeEmojiCommandService.restore(command);
    }
  }

  private MemeEmojiApprovalActor resolveDraftApprovalActor(boolean isAdmin, boolean isIllustrator) {
    // 1) ADMIN인 경우 이번 draft 승인/반려 주체를 ADMIN으로 고정
    if (isAdmin) return MemeEmojiApprovalActor.ADMIN;

    // 2) 그 외에는 ILLUSTRATOR가 draft 승인/반려 주체가 되도록 계산
    if (isIllustrator) return MemeEmojiApprovalActor.ILLUSTRATOR;

    // 3) 정책에서 걸러졌어야 하는 케이스이므로 방어적으로 예외 처리
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ACTOR_REQUIRED);
  }

  private MemeEmojiStatus resolveDraftApproveStatus(
      MemeEmojiApprovalActor actor, MemeEmoji memeEmoji) {
    // 1) ADMIN이 승인하는 경우 illustrator 승인 이력이 이미 있으면 바로 APPROVED로 전이
    if (MemeEmojiApprovalActor.ADMIN.equals(actor)) {
      return Boolean.TRUE.equals(memeEmoji.getDraftApprovedByIllustrator())
          ? MemeEmojiStatus.APPROVED
          : MemeEmojiStatus.DRAFT_ADMIN_APPROVED;
    }

    // 2) ILLUSTRATOR가 승인하는 경우 admin 승인 이력이 이미 있으면 바로 APPROVED로 전이
    if (MemeEmojiApprovalActor.ILLUSTRATOR.equals(actor)) {
      return Boolean.TRUE.equals(memeEmoji.getDraftApprovedByAdmin())
          ? MemeEmojiStatus.APPROVED
          : MemeEmojiStatus.DRAFT_ILLUSTRATOR_APPROVED;
    }

    // 3) 지원하지 않는 주체라면 방어적으로 예외 처리
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNSUPPORTED_ACTOR);
  }

  private MemeEmojiApprovalActor resolveFinalApprovalActor(boolean isAdmin, boolean isOwner) {
    // 1) ADMIN인 경우 이번 final 승인/반려 주체를 ADMIN으로 고정
    if (isAdmin) return MemeEmojiApprovalActor.ADMIN;

    // 2) 그 외에는 초안 소유자가 final 승인/반려 주체가 되도록 계산
    if (isOwner) return MemeEmojiApprovalActor.OWNER;

    // 3) 정책에서 걸러졌어야 하는 케이스이므로 방어적으로 예외 처리
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ACTOR_REQUIRED);
  }

  private MemeEmojiStatus resolveFinalApproveStatus(
      MemeEmojiApprovalActor actor, MemeEmoji memeEmoji) {
    // 1) ADMIN이 승인하는 경우 owner 승인 이력이 이미 있으면 바로 ACTIVE로 전이
    if (MemeEmojiApprovalActor.ADMIN.equals(actor)) {
      return Boolean.TRUE.equals(memeEmoji.getFinalApprovedByOwner())
          ? MemeEmojiStatus.ACTIVE
          : MemeEmojiStatus.FINAL_ADMIN_APPROVED;
    }
    // 2) OWNER가 승인하는 경우 admin 승인 이력이 이미 있으면 바로 ACTIVE로 전이
    if (MemeEmojiApprovalActor.OWNER.equals(actor)) {
      return Boolean.TRUE.equals(memeEmoji.getFinalApprovedByAdmin())
          ? MemeEmojiStatus.ACTIVE
          : MemeEmojiStatus.FINAL_OWNER_APPROVED;
    }

    // 3) 지원하지 않는 주체라면 방어적으로 예외 처리
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNSUPPORTED_ACTOR);
  }
}

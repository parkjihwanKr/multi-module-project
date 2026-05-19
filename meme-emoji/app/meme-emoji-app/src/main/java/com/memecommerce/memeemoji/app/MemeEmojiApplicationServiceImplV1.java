package com.memecommerce.memeemoji.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.file.port.usecase.command.memeemoji.CreateMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.command.memeemoji.PatchMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.service.MemeEmojiQueryServiceV1;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.CreateMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.DeleteMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.PatchMemeEmojiCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.usecase.command.RejectMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.usecase.request.ConfirmMemeEmojiPaymentRequest;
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
import com.memecommerce.memeemoji.usecase.response.ConfirmMemeEmojiPaymentResponse;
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
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiApplicationServiceImplV1 implements MemeEmojiApplicationServiceV1 {
  private static final String PAYMENT_TARGET_TYPE_MEME_EMOJI = "MEME_EMOJI";

  // 내부 BC
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiPolicies policies;

  // 외부 BC
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final FileOutboundPortV1 fileOutboundPort;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;
  private final PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private final MemeEmojiNotificationOrchestrator memeEmojiNotificationOrchestrator;

  @Override
  public CreateMemeEmojiDraftResponse createDraft(CreateMemeEmojiDraftRequest request) {
    // 1) 요청 사용자의 신원 정보를 먼저 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 연결된 meme/emoji 가 실제로 존재하는지 확인
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(request.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getById(request.getEmojiId());
    boolean isDerivative = emojiPackSnapshot.isDerivative();

    // 3) draft 생성 정책 기준으로 권한과 파생 여부를 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(userIdentitySnapshot.getRole());
    policies.createDraft().validateCanCreateDraft(isAdmin, isDerivative);

    // 4) emoji 소유자의 닉네임을 illustrator 정보로 사용
    String emojiIllustrator = userQueryOutboundPort.getNickname(emojiPackSnapshot.getOwnerSub());

    // 5) draft 생성 command 를 만들고 실제 draft 를 생성
    CreateMemeEmojiDraftCommand command = CreateMemeEmojiDraftCommand.of(
        userIdentitySnapshot.getSub(),
        memeSnapshot.getId(),
        emojiPackSnapshot.getId(),
        emojiIllustrator,
        request.getName(),
        request.getDescription(),
        request.getDetails(),
        request.getAmount(),
        request.getPrice());
    MemeEmoji memeEmoji = memeEmojiCommandService.createDraft(command);

    // 6) draft 생성 이후 emoji 담당자와 관리자에게 작업 요청 알림을 전송
    memeEmojiNotificationOrchestrator.sendCreateDraftNotifications(
        userIdentitySnapshot,
        memeSnapshot,
        emojiPackSnapshot,
        memeEmoji);

    // 7) 생성 결과를 응답 모델로 변환해 반환
    return CreateMemeEmojiDraftResponse.from(memeEmoji);
  }

  @Override
  public ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request) {
    // 1) 요청 사용자의 신원과 대상 draft 엔티티를 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmoji before = getValidMemeEmoji(request.getId());
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(before.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getById(before.getEmojiId());

    // 2) draft 승인 정책 기준으로 역할과 상태를 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(identity.getRole());
    policies.approveDraft().validateCanApproveDraft(isAdmin, isIllustrator, before);

    // 3) 이번 승인 주체와 다음 상태를 계산
    MemeEmojiApprovalActor actor = resolveDraftApprovalActor(isAdmin, isIllustrator);
    MemeEmojiStatus nextStatus = resolveDraftApproveStatus(actor, before);

    // 4) command 로 승인 상태를 반영
    MemeEmoji after = memeEmojiCommandService.approveDraft(
        ApproveMemeEmojiDraftCommand.of(before.getId(), actor, before.getStatus(), nextStatus));

    // 5) 초안 심사 결과 알림은 승인 플로우가 최종 확정된 경우에만 생성자에게 전송
    //    - 두 심사자가 모두 승인해서 APPROVED 로 끝난 경우 승인 알림 전송
    //    - 한 명이라도 reject 해서 REJECTED 로 끝난 경우 반려 알림 전송
    //    - 중간 상태(DRAFT_ADMIN_APPROVED, DRAFT_ILLUSTRATOR_APPROVED) 에서는 알림을 보내지 않음
    memeEmojiNotificationOrchestrator.sendDraftDecisionNotification(
        identity,
        memeSnapshot,
        emojiPackSnapshot,
        after);

    // 6) 승인 결과를 응답 모델로 변환해 반환
    return ApproveMemeEmojiDraftResponse.from(after);
  }

  @Override
  public RejectMemeEmojiDraftResponse rejectDraft(RejectMemeEmojiDraftRequest request) {
    // 1) 요청 사용자의 신원과 대상 draft 엔티티를 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmoji before = getValidMemeEmoji(request.getId());
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(before.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getById(before.getEmojiId());

    // 2) draft 반려 정책 기준으로 역할과 상태를 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(identity.getRole());
    policies.rejectDraft().validateCanRejectDraft(isAdmin, isIllustrator, before);

    // 3) 반려 주체를 계산하고 command 로 상태를 반영
    MemeEmojiApprovalActor actor = resolveDraftApprovalActor(isAdmin, isIllustrator);
    MemeEmoji after = memeEmojiCommandService.rejectDraft(
        RejectMemeEmojiDraftCommand.of(
            before.getId(), actor, before.getStatus(), MemeEmojiReason.fromCode(request.getReason())));

    // 4) 초안 심사 결과 알림은 반려/승인이 최종 확정된 경우에만 생성자에게 전송
    //    - reject 는 즉시 최종 상태가 되므로 REJECTED 결과 알림이 발송됨
    //    - 중간 승인 상태만 남는 경우에는 알림을 보내지 않음
    memeEmojiNotificationOrchestrator.sendDraftDecisionNotification(
        identity,
        memeSnapshot,
        emojiPackSnapshot,
        after);

    // 5) 반려 결과를 응답 모델로 변환해 반환
    return RejectMemeEmojiDraftResponse.from(after);
  }

  @Override
  public CreateMemeEmojiResponse create(CreateMemeEmojiRequest request) {
    // 1) 요청 사용자의 신원과 파일 처리 권한 정보를 먼저 확인
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    userQueryOutboundPort.getUserFileIdentitySnapshot(userIdentitySnapshot.getSub());

    // 2) 기존 meme-emoji 상태를 조회하고 생성 가능 여부를 검증
    MemeEmoji before = getValidMemeEmoji(request.getId());
    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(userIdentitySnapshot.getRole());
    boolean isOwner = userIdentitySnapshot.getSub().equals(before.getOwnerSub());
    boolean isDeleted = before.getIsDeleted();
    policies.create().validateCanCreate(isIllustrator, isOwner, isDeleted, before.getStatus());

    // 3) 연결된 meme/emoji 가 사전에 존재하는지 다시 확인
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(before.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getById(before.getEmojiId());

    // 4) 업로드한 이미지 메타를 file BC 에 전달해 실제 파일을 생성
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

    // 5) draft 승인 완료 상태를 final 대기 상태로 넘기기 위해 create command 를 수행
    MemeEmoji created = memeEmojiCommandService.create(
        CreateMemeEmojiCommand.of(
            request.getId(),
            userIdentitySnapshot.getSub(),
            before.getStatus(),
            calculateDefaultFee(before.getPrice())));

    // 6) 최종안 이미지가 등록되었음을 밈모지 생성자에게 알림
    //    - 이 단계는 이모지 담당자가 최종안을 이미지와 함께 올린 시점
    //    - 생성자는 이 알림을 보고 최종 승인/반려를 진행
    memeEmojiNotificationOrchestrator.sendFinalProposalCreatedNotification(
        userIdentitySnapshot,
        memeSnapshot,
        emojiPackSnapshot,
        created);

    // 7) 파일 응답까지 포함한 최종 응답을 반환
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
  public ConfirmMemeEmojiPaymentResponse confirmPayment(ConfirmMemeEmojiPaymentRequest request) {
    userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    MemeEmoji memeEmoji = getValidMemeEmoji(request.getId());
    if (memeEmoji.getIsDeleted() || !MemeEmojiStatus.ACTIVE.equals(memeEmoji.getStatus())) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_ALLOW_TRANSIT_STATUS);
    }
    if (memeEmoji.getAmount() == null
        || BigDecimal.valueOf(request.getAmount()).compareTo(memeEmoji.getAmount()) != 0) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.REQUIRED_FIELDS, "결제 금액이 공란입니다.");
    }

    ConfirmProviderResult providerResult =
        paymentProviderGatewayService.confirmAndApply(
            ConfirmApplyProviderCommand.builder()
                .orderId(memeEmoji.getId())
                .productId(memeEmoji.getId())
                .provider("TOSS")
                .paymentKey(request.getPaymentKey())
                .idempotencyKey(request.getIdempotencyKey())
                .productPrice(memeEmoji.getAmount())
                .productQty(1L)
                .totalPrice(memeEmoji.getAmount())
                .currency(request.getCurrency())
                .build());

    paymentCommandOutboundPort.createTarget(
        CreateTargetPaymentCommand.builder()
            .targetType(PAYMENT_TARGET_TYPE_MEME_EMOJI)
            .targetId(memeEmoji.getId())
            .productId(memeEmoji.getId())
            .idempotencyKey(request.getIdempotencyKey())
            .productQty(1L)
            .provider(providerResult.getProvider())
            .amount(BigDecimal.valueOf(providerResult.getAmount()))
            .currency(providerResult.getCurrency())
            .providerPaymentKey(providerResult.getProviderPaymentKey())
            .providerStatus(providerResult.getProviderStatus())
            .paymentMethod(providerResult.getMethod())
            .approvedAt(providerResult.getApprovedAt())
            .rawReceipt(providerResult.getRawReceipt())
            .build());

    if (!"DONE".equals(providerResult.getProviderStatus())) {
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.REQUIRED_FIELDS, "payment was not completed");
    }

    return ConfirmMemeEmojiPaymentResponse.from(memeEmoji);
  }

  @Override
  public ApproveMemeEmojiFinalResponse approveFinal(ApproveMemeEmojiFinalRequest request) {
    // 1) 요청 사용자의 신원과 최종 승인 대상 엔티티를 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmoji before = getValidMemeEmoji(request.getId());
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(before.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getById(before.getEmojiId());

    // 2) final 승인 정책 기준으로 역할과 상태를 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isOwner = identity.getSub().equals(before.getOwnerSub());
    policies.approveFinal().validateCanApproveFinal(isAdmin, isOwner, before);

    // 3) 이번 승인 주체와 다음 상태를 계산
    MemeEmojiApprovalActor actor = resolveFinalApprovalActor(isAdmin, isOwner);
    MemeEmojiStatus nextStatus = resolveFinalApproveStatus(actor, before);

    // 4) command 로 승인 상태를 반영
    MemeEmoji after = memeEmojiCommandService.approveFinal(
        ApproveMemeEmojiFinalCommand.of(before.getId(), actor, before.getStatus(), nextStatus));

    // 5) 최종안 승인 알림은 실제 최종 상태가 확정된 경우에만 이모지 담당자에게 전송
    //    - ACTIVE 로 끝난 경우 최종 승인 완료 알림 전송
    //    - 중간 상태(FINAL_ADMIN_APPROVED, FINAL_OWNER_APPROVED) 에서는 알림을 보내지 않음
    memeEmojiNotificationOrchestrator.sendFinalDecisionNotification(
        identity,
        memeSnapshot,
        emojiPackSnapshot,
        after);

    // 6) 승인 결과를 응답 모델로 변환해 반환
    return ApproveMemeEmojiFinalResponse.from(after);
  }

  @Override
  public RejectMemeEmojiFinalResponse rejectFinal(RejectMemeEmojiFinalRequest request) {
    // 1) 요청 사용자의 신원과 최종 반려 대상 엔티티를 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmoji before = getValidMemeEmoji(request.getId());
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(before.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getById(before.getEmojiId());

    // 2) final 반려 정책 기준으로 역할과 상태를 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isOwner = identity.getSub().equals(before.getOwnerSub());
    policies.rejectFinal().validateCanRejectFinal(isAdmin, isOwner, before);

    // 3) 반려 주체를 계산하고 command 로 상태와 반려 사유 enum 을 반영
    MemeEmojiApprovalActor actor = resolveFinalApprovalActor(isAdmin, isOwner);
    MemeEmoji after = memeEmojiCommandService.rejectFinal(
        RejectMemeEmojiFinalCommand.of(
            before.getId(), actor, before.getStatus(), MemeEmojiReason.fromCode(request.getReason())));

    // 4) 최종안 반려가 확정되었음을 이모지 담당자에게 알림
    //    - rejectFinal reason 은 enum 으로 저장되며
    //    - 알림 메시지에도 반려 사유 코드가 함께 포함됨
    memeEmojiNotificationOrchestrator.sendFinalDecisionNotification(
        identity,
        memeSnapshot,
        emojiPackSnapshot,
        after);

    // 5) 반려 결과를 응답 모델로 변환해 반환
    return RejectMemeEmojiFinalResponse.from(after);
  }

  @Override
  public PatchMemeEmojiResponse patch(PatchMemeEmojiRequest request) {
    // 1) 요청 사용자의 신원과 수정 대상 엔티티를 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmoji before = getValidMemeEmoji(request.getId());

    // 2) patch 정책 기준으로 소유권과 상태를 검증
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

    // 4) patch command 를 수행해 수정 내용과 상태를 반영
    MemeEmoji patched = memeEmojiCommandService.patch(
        PatchMemeEmojiCommand.of(
            request.getId(),
            userIdentitySnapshot.getSub(),
            request.getName(),
            request.getDescription(),
            request.getDetails()));

    // 5) 수정 결과를 응답 모델로 변환해 반환
    return PatchMemeEmojiResponse.from(patched);
  }

  @Override
  public GetMemeEmojiResponse get(GetMemeEmojiRequest request) {
    // 1) 대상 meme-emoji 를 먼저 조회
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
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getById(memeEmoji.getEmojiId());

    // 5) 최종 상세 응답을 반환
    return GetMemeEmojiResponse.from(memeEmoji, memeSnapshot.getName(), emojiPackSnapshot.getName());
  }

  @Override
  public PageResult<GetSummarizedMemeEmojiResponse> getSummarized(
      GetSummarizedMemeEmojiPageRequest request) {
    // 1) 요약 조회용 query 를 구성
    GetSummarizedMemeEmojiQuery query = GetSummarizedMemeEmojiQuery.from(request);

    // 2) 요약 페이지 결과를 조회
    PageResult<GetSummarizedMemeEmojiResult> pageResult =
        memeEmojiQueryService.getSummaries(query);

    // 3) 조회 결과를 응답 모델로 매핑해 반환
    return pageResult.mapItems(GetSummarizedMemeEmojiResponse::from);
  }

  private MemeEmoji getValidMemeEmoji(String id) {
    // 1) 대상 meme-emoji 를 먼저 조회
    MemeEmoji before = memeEmojiQueryService.getById(id);

    // 2) 연결된 meme/emoji 가 사전에 존재하는지 확인
    memeQueryOutboundPort.getById(before.getMemeId());
    emojiQueryOutboundPort.getById(before.getEmojiId());

    // 3) 검증된 엔티티를 그대로 반환
    return before;
  }

  @Override
  public void softDeleteOrRestore(DeleteMemeEmojiRequest request) {
    // 0) 요청 값 추출
    final String sub = request.getSub();
    final String id = request.getId();
    final boolean flag = request.isDeleted();

    // 1) 사용자 신원을 확인
    userQueryOutboundPort.getIdentitySnapshot(sub);

    // 2) 대상 밈모지를 조회
    MemeEmoji memeEmoji = memeEmojiQueryService.getById(id);

    // 3) 삭제/복구 정책을 검증
    boolean isOwner = memeEmoji.getOwnerSub().equals(sub);
    boolean allowDeleted = memeEmoji.getIsDeleted() != flag;
    policies.softDelete().validateCanSoftDelete(isOwner, allowDeleted);

    // 4) 삭제 플래그에 따라 soft delete 또는 restore 처리
    DeleteMemeEmojiCommand command = DeleteMemeEmojiCommand.of(id, flag);
    if (flag) {
      memeEmojiCommandService.softDelete(command);
    } else {
      memeEmojiCommandService.restore(command);
    }
  }

  private MemeEmojiApprovalActor resolveDraftApprovalActor(boolean isAdmin, boolean isIllustrator) {
    // 1) ADMIN 은 draft 승인/반려 주체를 ADMIN 으로 고정
    if (isAdmin) return MemeEmojiApprovalActor.ADMIN;
    // 2) 그 외에는 ILLUSTRATOR 가 draft 승인/반려 주체
    if (isIllustrator) return MemeEmojiApprovalActor.ILLUSTRATOR;
    // 3) 허용되지 않은 경우 방어적으로 예외 처리
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ACTOR_REQUIRED);
  }

  private MemeEmojiStatus resolveDraftApproveStatus(
      MemeEmojiApprovalActor actor, MemeEmoji memeEmoji) {
    // 1) ADMIN 승인 시 illustrator 승인 여부를 기준으로 다음 상태를 계산
    if (MemeEmojiApprovalActor.ADMIN.equals(actor)) {
      return Boolean.TRUE.equals(memeEmoji.getDraftApprovedByIllustrator())
          ? MemeEmojiStatus.APPROVED
          : MemeEmojiStatus.DRAFT_ADMIN_APPROVED;
    }

    // 2) ILLUSTRATOR 승인 시 admin 승인 여부를 기준으로 다음 상태를 계산
    if (MemeEmojiApprovalActor.ILLUSTRATOR.equals(actor)) {
      return Boolean.TRUE.equals(memeEmoji.getDraftApprovedByAdmin())
          ? MemeEmojiStatus.APPROVED
          : MemeEmojiStatus.DRAFT_ILLUSTRATOR_APPROVED;
    }

    // 3) 지원하지 않는 주체는 예외 처리
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNSUPPORTED_ACTOR);
  }

  private MemeEmojiApprovalActor resolveFinalApprovalActor(boolean isAdmin, boolean isOwner) {
    // 1) ADMIN 은 final 승인/반려 주체를 ADMIN 으로 고정
    if (isAdmin) return MemeEmojiApprovalActor.ADMIN;
    // 2) 그 외에는 생성자(OWNER)가 final 승인/반려 주체
    if (isOwner) return MemeEmojiApprovalActor.OWNER;
    // 3) 허용되지 않은 경우 방어적으로 예외 처리
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ACTOR_REQUIRED);
  }

  private MemeEmojiStatus resolveFinalApproveStatus(
      MemeEmojiApprovalActor actor, MemeEmoji memeEmoji) {
    // 1) ADMIN 승인 시 owner 승인 여부를 기준으로 다음 상태를 계산
    if (MemeEmojiApprovalActor.ADMIN.equals(actor)) {
      return Boolean.TRUE.equals(memeEmoji.getFinalApprovedByOwner())
          ? MemeEmojiStatus.ACTIVE
          : MemeEmojiStatus.FINAL_ADMIN_APPROVED;
    }
    // 2) OWNER 승인 시 admin 승인 여부를 기준으로 다음 상태를 계산
    if (MemeEmojiApprovalActor.OWNER.equals(actor)) {
      return Boolean.TRUE.equals(memeEmoji.getFinalApprovedByAdmin())
          ? MemeEmojiStatus.ACTIVE
          : MemeEmojiStatus.FINAL_OWNER_APPROVED;
    }

    // 3) 지원하지 않는 주체는 예외 처리
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNSUPPORTED_ACTOR);
  }

  private BigDecimal calculateDefaultFee(BigDecimal price) {
    if (price == null) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.REQUIRED_FIELDS, "price");
    }
    return price.multiply(new BigDecimal("0.10")).setScale(0, RoundingMode.HALF_UP);
  }
}

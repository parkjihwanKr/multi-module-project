package com.memecommerce.memeemoji.app;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.app.payload.MemeEmojiCatalogPayload;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiTargetSnapshot;
import com.memecommerce.memeemoji.contract.app.ApproveMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiRequesterFinalRequest;
import com.memecommerce.memeemoji.contract.usecase.request.FinalMemeEmojiImageDecisionRequest;
import com.memecommerce.memeemoji.contract.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.contract.usecase.response.ApproveMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRefStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCommissionRejectReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiTxnServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiDraftCommand;
import com.memecommerce.memeemoji.port.usecase.command.ApproveMemeEmojiFinalCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;
import com.memecommerce.memeemoji.port.usecase.result.RejectMemeEmojiTxnResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ApproveMemeEmojiApplicationServiceImplV1
    implements ApproveMemeEmojiApplicationServiceV1 {
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiTxnServiceV1 memeEmojiTxnService;
  private final MemeEmojiPolicies policies;

  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final MemeEmojiNotificationOrchestrator memeEmojiNotificationOrchestrator;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  @Override
  public ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request) {
    // 1) 요청 사용자의 신원과 대상 draft 엔티티를 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmojiTargetSnapshot targetSnapshot = getTargetSnapshot(request.getId());
    MemeEmojiPack before = targetSnapshot.getMemeEmojiPack();

    // 2) 밈/이모지/밈모지를 모두 검증 및 보유한 객체로 리턴
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(identity.getRole());
    policies.approveDraft().validateCanApproveDraft(isAdmin, isIllustrator, before);

    // 3) draft 승인 정책 기준으로 역할과 상태를 검증
    MemeEmojiApprovalActor actor = resolveDraftApprovalActor(isAdmin, isIllustrator);
    MemeEmojiPackStatus nextStatus = resolveDraftApproveStatus(actor, before);

    // 4) CommerceCatalog
    String catalogPayloadToJson = null;
    String catalogOutboxId = null;
    if (MemeEmojiPackStatus.FINAL_PENDING.equals(nextStatus)) {
      String ownerNickname = userQueryOutboundPort.getNickname(before.getOwnerSub());
      catalogPayloadToJson = commerceCatalogOutboxOutboundPort.serialize(
          SerializeProductCatalogCommand.ofMemeEmojiDraft(
              before.getId(), before.getName(), before.getDescription(), before.getOwnerSub(),
              ownerNickname, before.getTags().stream().map(CatalogTag::getCode).toList(),
              MemeEmojiPackStatus.DRAFT_APPROVED.getCode(),
              UseCaseSupport.isoInstant(before.getCreatedAt())));
      catalogOutboxId = commerceCatalogOutboxOutboundPort.generateId();
    }

    // 5) command 로 승인 상태를 반영
    if (catalogOutboxId == null && catalogPayloadToJson == null) {
      MemeEmojiPack after = memeEmojiCommandService.approveDraft(
          ApproveMemeEmojiDraftCommand.of(
              before.getId(), actor, before.getStatus(), nextStatus));

      // 7) 승인 결과를 응답 모델로 변환해 반환
      return ApproveMemeEmojiDraftResponse.of(
          after.getId(),
          after.getStatus().getCode(),
          UseCaseSupport.isoInstant(after.getUpdatedAt()));
    }else {
      ApproveMemeEmojiTxnResult afterResult = memeEmojiTxnService.approveDraft(
          ApproveMemeEmojiDraftTxnCommand.of(
              before.getId(), before.getOwnerSub(), before.getName(), actor, before.getStatus(),
              nextStatus, before.getVer(), catalogOutboxId, catalogPayloadToJson));
      // 6) 초안 심사 결과 알림은 승인 플로우가 최종 확정된 경우에만 생성자에게 전송
      //    - 두 심사자가 모두 승인해서 APPROVED 로 끝난 경우 승인 알림 전송
      //    - 한 명이라도 reject 해서 REJECTED 로 끝난 경우 반려 알림 전송
      //    - 중간 상태(DRAFT_ADMIN_APPROVED, DRAFT_ILLUSTRATOR_APPROVED) 에서는 알림을 보내지 않음
      memeEmojiNotificationOrchestrator.sendDraftDecisionNotification(
          identity,
          targetSnapshot.getMemeSnapshot(),
          targetSnapshot.getEmojiPackSnapshot(),
          afterResult);

      // 7) 승인 결과를 응답 모델로 변환해 반환
      return ApproveMemeEmojiDraftResponse.of(
          afterResult.getId(),
          afterResult.getStatus().getCode(),
          UseCaseSupport.isoInstant(afterResult.getUpdatedAt()));
    }
  }

  @Override
  public ApproveMemeEmojiFinalResponse approveFinalByRequester(ApproveMemeEmojiRequesterFinalRequest request) {
    // 1) 요청자와 최종안 제출 대상을 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmojiTargetSnapshot targetSnapshot = getTargetSnapshot(request.getId());
    MemeEmojiPack before = targetSnapshot.getMemeEmojiPack();

    boolean isOwner = identity.getSub().equals(before.getOwnerSub());
    policies.approveFinalByRequester().validateCanApproveFinal(before, isOwner);

    List<MemeEmojiImageRef> decidedImageRefs = applyFinalImageDecisions(before, request.getImageDecisions());
    if (hasRejectedImage(request.getImageDecisions())) {
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.INVALID_ARGUMENT);
    }
    MemeEmojiPack after = memeEmojiCommandService.approveFinal(
        ApproveMemeEmojiFinalCommand.ofRequester(
            before.getId(), before.getStatus(), MemeEmojiPackStatus.FINAL_OWNER_APPROVED,
            decidedImageRefs, request.getName(), request.getDescription(), request.getSaleStartAt(),
            request.getSaleEndAt(), request.getPrice(), request.getTags()));
    return ApproveMemeEmojiFinalResponse.of(
        after.getId(), after.getStatus().getCode(), UseCaseSupport.isoInstant(after.getUpdatedAt()));
  }

  @Override
  public ApproveMemeEmojiFinalResponse approveFinalByAdmin(ApproveMemeEmojiFinalRequest request) {
    // 1) 관리자와 요청자 1차 승인 완료 대상을 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmojiTargetSnapshot targetSnapshot = getTargetSnapshot(request.getId());
    MemeEmojiPack before = targetSnapshot.getMemeEmojiPack();

    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    policies.approveFinalByAdmin().validateCanApproveFinal(before, isAdmin);

    return approveFinal(
        request,
        identity,
        targetSnapshot,
        MemeEmojiApprovalActor.ADMIN,
        MemeEmojiPackStatus.PAYMENT_PENDING);
  }

  private ApproveMemeEmojiFinalResponse approveFinal(
      ApproveMemeEmojiFinalRequest request,
      UserIdentitySnapshot identity,
      MemeEmojiTargetSnapshot targetSnapshot,
      MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus nextStatus) {
    MemeEmojiPack before = targetSnapshot.getMemeEmojiPack();

    // 2) 이미지 승인 결과를 반영
    List<MemeEmojiImageRef> decidedImageRefs = applyFinalImageDecisions(
        before,
        request.getImageDecisions());

    // 3) 반려 이미지가 있으면 최종안을 반려
    if (hasRejectedImage(request.getImageDecisions())) {
      MemeEmojiPackCommissionRejectReason reason = resolveFirstRejectReason(request.getImageDecisions());
      RejectMemeEmojiTxnResult rejectResult = memeEmojiTxnService.rejectFinal(
          RejectMemeEmojiFinalTxnCommand.of(
              before.getId(), before.getOwnerSub(), before.getName(), actor, before.getStatus(),
              reason, null, decidedImageRefs, MemeEmojiApprovalActor.OWNER.equals(actor),
              before.getVer(),
              commerceCatalogOutboxOutboundPort.generateId(),
              serializeCatalogPayload(before, decidedImageRefs, MemeEmojiPackStatus.FINAL_REJECTED)));
      memeEmojiNotificationOrchestrator.sendFinalDecisionNotification(
          identity,
          targetSnapshot.getMemeSnapshot(),
          targetSnapshot.getEmojiPackSnapshot(),
          rejectResult);
      return ApproveMemeEmojiFinalResponse.builder()
          .id(rejectResult.getId())
          .status(rejectResult.getStatus().getCode())
          .updatedAt(UseCaseSupport.isoInstant(rejectResult.getUpdatedAt()))
          .build();
    }

    // 4) 요청자 1차 승인 후에만 관리자 2차 승인 및 결제 대기 상태로 전이
    if (MemeEmojiPackStatus.PAYMENT_PENDING.equals(nextStatus)) {
      ApproveMemeEmojiTxnResult approveResult = memeEmojiTxnService.approveFinal(
          ApproveMemeEmojiFinalTxnCommand.of(
              before.getId(), before.getOwnerSub(), before.getName(), actor, before.getStatus(),
              nextStatus, decidedImageRefs, before.getVer(),
              commerceCatalogOutboxOutboundPort.generateId(),
              serializeCatalogPayload(before, decidedImageRefs, nextStatus)));
      memeEmojiNotificationOrchestrator.sendFinalDecisionNotification(
          identity,
          targetSnapshot.getMemeSnapshot(),
          targetSnapshot.getEmojiPackSnapshot(),
          approveResult);
      return ApproveMemeEmojiFinalResponse.of(
          approveResult.getId(),
          approveResult.getStatus().getCode(),
          UseCaseSupport.isoInstant(approveResult.getUpdatedAt()));
    }

    MemeEmojiPack after = memeEmojiCommandService.approveFinal(
        ApproveMemeEmojiFinalCommand.of(
            before.getId(),
            actor,
            before.getStatus(),
            nextStatus,
            decidedImageRefs));

    // 5) 요청자 1차 승인 단계에서는 최종 승인 알림을 보내지 않음

    // 6) 요청자 1차 승인 결과를 반환
    return ApproveMemeEmojiFinalResponse.of(
        after.getId(), after.getStatus().getCode(),
        UseCaseSupport.isoInstant(after.getUpdatedAt()));
  }

  private MemeEmojiApprovalActor resolveDraftApprovalActor(boolean isAdmin, boolean isIllustrator) {
    if (isAdmin) return MemeEmojiApprovalActor.ADMIN;
    if (isIllustrator) return MemeEmojiApprovalActor.ILLUSTRATOR;
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ACTOR_REQUIRED);
  }

  private MemeEmojiPackStatus resolveDraftApproveStatus(
      MemeEmojiApprovalActor actor, MemeEmojiPack memeEmojiPack) {
    if (MemeEmojiApprovalActor.ADMIN.equals(actor)) {
      return Boolean.TRUE.equals(memeEmojiPack.getDraftApprovedByIllustrator())
          ? MemeEmojiPackStatus.FINAL_PENDING
          : MemeEmojiPackStatus.DRAFT_ADMIN_APPROVED;
    }
    if (MemeEmojiApprovalActor.ILLUSTRATOR.equals(actor)) {
      return Boolean.TRUE.equals(memeEmojiPack.getDraftApprovedByAdmin())
          ? MemeEmojiPackStatus.FINAL_PENDING
          : MemeEmojiPackStatus.DRAFT_ILLUSTRATOR_APPROVED;
    }
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.UNSUPPORTED_ACTOR);
  }

  private boolean hasRejectedImage(List<FinalMemeEmojiImageDecisionRequest> decisions) {
    return decisions.stream().anyMatch(decision -> !decision.isApprove());
  }

  private MemeEmojiPackCommissionRejectReason resolveFirstRejectReason(
      List<FinalMemeEmojiImageDecisionRequest> decisions) {
    return decisions.stream()
        .filter(decision -> !decision.isApprove())
        .map(FinalMemeEmojiImageDecisionRequest::getRejectReason)
        .map(MemeEmojiPackCommissionRejectReason::fromCode)
        .findFirst()
        .orElse(MemeEmojiPackCommissionRejectReason.OTHER);
  }

  private List<MemeEmojiImageRef> applyFinalImageDecisions(
      MemeEmojiPack memeEmojiPack,
      List<FinalMemeEmojiImageDecisionRequest> decisions) {
    Map<String, FinalMemeEmojiImageDecisionRequest> decisionByImageId = decisions.stream()
        .collect(Collectors.toMap(
            FinalMemeEmojiImageDecisionRequest::getImageId,
            Function.identity()));

    return memeEmojiPack.getMemeEmojiImageRefs().stream()
        .map(ref -> applyFinalImageDecision(ref, decisionByImageId.get(ref.getFileId())))
        .toList();
  }

  private String serializeCatalogPayload(
      MemeEmojiPack memeEmojiPack,
      List<MemeEmojiImageRef> imageRefs,
      MemeEmojiPackStatus status) {
    String ownerNickname = userQueryOutboundPort.getNickname(memeEmojiPack.getOwnerSub());
    return MemeEmojiCatalogPayload.of(memeEmojiPack, imageRefs, ownerNickname, status)
        .toJson(commerceCatalogOutboxOutboundPort);
  }

  private MemeEmojiImageRef applyFinalImageDecision(
      MemeEmojiImageRef ref, FinalMemeEmojiImageDecisionRequest decision) {
    if (decision == null)
      throw new MemeEmojiCustomException(
          MemeEmojiExceptionCode.NOT_EXIST_REQUESTED_IMAGE_DECISION);

    MemeEmojiImageRefStatus status = decision.isApprove()
        ? MemeEmojiImageRefStatus.APPROVED
        : MemeEmojiImageRefStatus.REJECTED;
    String rejectReason = decision.isApprove() ? null : decision.getRejectReason();
    return ref.withDecision(status, rejectReason);
  }

  private MemeEmojiTargetSnapshot getTargetSnapshot(String id) {
    MemeEmojiPack memeEmojiPack = memeEmojiQueryService.getById(id);
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(memeEmojiPack.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getSnapshotById(memeEmojiPack.getEmojiId());
    return MemeEmojiTargetSnapshot.of(memeSnapshot, emojiPackSnapshot, memeEmojiPack);
  }
}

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
import com.memecommerce.memeemoji.app.supoort.MemeEmojiTargetSnapshot;
import com.memecommerce.memeemoji.contract.app.RejectMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.request.FinalMemeEmojiImageDecisionRequest;
import com.memecommerce.memeemoji.contract.usecase.request.RejectMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.contract.usecase.request.RejectMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.contract.usecase.response.RejectMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.contract.usecase.response.RejectMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRefStatus;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiTxnServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiDraftTxnCommand;
import com.memecommerce.memeemoji.port.usecase.command.txn.RejectMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.result.RejectMemeEmojiTxnResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RejectMemeEmojiApplicationServiceImplV1
    implements RejectMemeEmojiApplicationServiceV1 {
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiTxnServiceV1 txnService;
  private final MemeEmojiPolicies policies;

  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final MemeEmojiNotificationOrchestrator memeEmojiNotificationOrchestrator;
  private final CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort;

  @Override
  public RejectMemeEmojiDraftResponse rejectDraft(RejectMemeEmojiDraftRequest request) {
    // 1) 요청 사용자의 신원과 대상 draft 엔티티를 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmojiTargetSnapshot targetSnapshot = getTargetSnapshot(request.getId());
    MemeEmojiPack before = targetSnapshot.getMemeEmojiPack();

    // 2) draft 반려 정책 기준으로 역할과 상태를 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(identity.getRole());
    policies.rejectDraft().validateCanRejectDraft(isAdmin, isIllustrator, before);

    // 3) CommerceCatalogOutbox payload 작성
    String catalogPayloadToJson = commerceCatalogOutboxOutboundPort.serialize(
      SerializeProductCatalogCommand.of(
          before.getId(), before.getName(), before.getDescription(),
          before.getPrice().toPlainString(), null, null,
          before.getOwnerSub(), userQueryOutboundPort.getNickname(before.getOwnerSub()), null,
          before.getTags().stream().map(CatalogTag::getCode).toList(),
          before.getSearchable(), before.getSearchBoostScore(),
          MemeEmojiPackStatus.DRAFT_REJECTED.getCode(),
          UseCaseSupport.isoInstant(before.getCreatedAt()),
          UseCaseSupport.isoInstant(before.getSaleStartAt()),
          UseCaseSupport.isoInstant(before.getSaleEndAt())));
    String catalogOutboxId = commerceCatalogOutboxOutboundPort.generateId();

    // 4) 반려 주체를 계산하고 command 로 상태를 반영
    MemeEmojiApprovalActor actor = resolveDraftApprovalActor(isAdmin, isIllustrator);
    RejectMemeEmojiTxnResult afterResult = txnService.rejectDraft(
        RejectMemeEmojiDraftTxnCommand.of(
            before.getId(),
            before.getOwnerSub(),
            before.getName(),
            actor,
            before.getStatus(),
            MemeEmojiPackCancelReason.fromCode(request.getReason()),
            request.getCancelReasonDetails(),
            before.getVer(),
            catalogOutboxId, catalogPayloadToJson));

    // 5) 초안 심사 결과 알림은 반려/승인이 최종 확정된 경우에만 생성자에게 전송
    //    - reject 는 즉시 최종 상태가 되므로 REJECTED 결과 알림이 발송됨
    //    - 중간 승인 상태만 남는 경우에는 알림을 보내지 않음
    memeEmojiNotificationOrchestrator.sendDraftDecisionNotification(
        identity,
        targetSnapshot.getMemeSnapshot(),
        targetSnapshot.getEmojiPackSnapshot(),
        afterResult);

    // 6) 반려 결과를 응답 모델로 변환해 반환
    return RejectMemeEmojiDraftResponse.of(
        afterResult.getId(),
        afterResult.getName(),
        afterResult.getStatus(),
        afterResult.getReason() == null ? null : afterResult.getReason().getCode(),
        afterResult.getUpdatedAt());
  }

  @Override
  public RejectMemeEmojiFinalResponse rejectFinal(RejectMemeEmojiFinalRequest request) {
    // 1) 요청 사용자의 신원과 최종 반려 대상 엔티티를 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmojiTargetSnapshot targetSnapshot = getTargetSnapshot(request.getId());
    MemeEmojiPack before = targetSnapshot.getMemeEmojiPack();

    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isOwner = identity.getSub().equals(before.getOwnerSub());
    policies.rejectFinal().validateCanRejectFinal(isAdmin, isOwner, before);

    // 3) 반려 주체를 계산하고 command 로 상태와 반려 사유 enum 을 반영
    MemeEmojiApprovalActor actor = resolveFinalApprovalActor(isAdmin, isOwner);
    List<MemeEmojiImageRef> decidedImageRefs = applyFinalImageDecisions(
        before,
        request.getImageDecisions());
    MemeEmojiPackCancelReason reason = resolveFirstRejectReason(request.getImageDecisions());
    RejectMemeEmojiTxnResult after = txnService.rejectFinal(
        RejectMemeEmojiFinalTxnCommand.of(
            before.getId(),
            before.getOwnerSub(),
            before.getName(),
            actor,
            before.getStatus(),
            reason,
            null,
            decidedImageRefs,
            MemeEmojiApprovalActor.OWNER.equals(actor),
            before.getVer(),
            commerceCatalogOutboxOutboundPort.generateId(),
            serializeCatalogPayload(before, decidedImageRefs, MemeEmojiPackStatus.FINAL_REJECTED)));

    // 4) 최종안 반려가 확정되었음을 이모지 담당자에게 알림
    //    - rejectFinal reason 은 enum 으로 저장되며
    //    - 알림 메시지에도 반려 사유 코드가 함께 포함됨
    memeEmojiNotificationOrchestrator.sendFinalDecisionNotification(
        identity,
        targetSnapshot.getMemeSnapshot(),
        targetSnapshot.getEmojiPackSnapshot(),
        after);

    // 5) 반려 결과를 응답 모델로 변환해 반환
    return RejectMemeEmojiFinalResponse.of(
        after.getId(),
        after.getName(),
        after.getStatus(),
        after.getReason() == null ? null : after.getReason().getCode(),
        after.getUpdatedAt());
  }

  private MemeEmojiApprovalActor resolveDraftApprovalActor(boolean isAdmin, boolean isIllustrator) {
    if (isAdmin) return MemeEmojiApprovalActor.ADMIN;
    // 2) 그 외에는 ILLUSTRATOR 가 draft 승인/반려 주체
    if (isIllustrator) return MemeEmojiApprovalActor.ILLUSTRATOR;
    // 3) 허용되지 않은 경우 방어적으로 예외 처리
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ACTOR_REQUIRED);
  }

  private MemeEmojiApprovalActor resolveFinalApprovalActor(boolean isAdmin, boolean isOwner) {
    // 1) ADMIN 은 final 승인/반려 주체를 ADMIN 으로 고정
    if (isAdmin) return MemeEmojiApprovalActor.ADMIN;
    // 2) 그 외에는 생성자(OWNER)가 final 승인/반려 주체
    if (isOwner) return MemeEmojiApprovalActor.OWNER;
    // 3) 허용되지 않은 경우 방어적으로 예외 처리
    throw new MemeEmojiCustomException(MemeEmojiExceptionCode.ACTOR_REQUIRED);
  }

  private MemeEmojiPackCancelReason resolveFirstRejectReason(
      List<FinalMemeEmojiImageDecisionRequest> decisions) {
    return decisions.stream()
        .filter(decision -> !decision.isApprove())
        .map(FinalMemeEmojiImageDecisionRequest::getRejectReason)
        .map(MemeEmojiPackCancelReason::fromCode)
        .findFirst()
        .orElse(MemeEmojiPackCancelReason.OTHER);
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
    return commerceCatalogOutboxOutboundPort.serialize(
        SerializeProductCatalogCommand.of(
            memeEmojiPack.getId(),
            memeEmojiPack.getName(),
            memeEmojiPack.getDescription(),
            memeEmojiPack.getPrice().toPlainString(),
            null,
            null,
            memeEmojiPack.getOwnerSub(),
            ownerNickname,
            resolveCoverImageKey(imageRefs),
            memeEmojiPack.getTags().stream().map(CatalogTag::getCode).toList(),
            memeEmojiPack.getSearchable(),
            memeEmojiPack.getSearchBoostScore(),
            status.getCode(),
            UseCaseSupport.isoInstant(memeEmojiPack.getCreatedAt()),
            UseCaseSupport.isoInstant(memeEmojiPack.getSaleStartAt()),
            UseCaseSupport.isoInstant(memeEmojiPack.getSaleEndAt())));
  }

  private String resolveCoverImageKey(List<MemeEmojiImageRef> imageRefs) {
    return imageRefs.stream()
        .filter(MemeEmojiImageRef::isPrimary)
        .filter(ref -> MemeEmojiImageRefStatus.APPROVED.equals(ref.getStatus()))
        .map(MemeEmojiImageRef::getKey)
        .findFirst()
        .orElse(null);
  }

  private MemeEmojiImageRef applyFinalImageDecision(
      MemeEmojiImageRef ref,
      FinalMemeEmojiImageDecisionRequest decision) {
    if (decision == null) {
      throw new IllegalArgumentException("review image id does not exist in meme emoji pack images.");
    }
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

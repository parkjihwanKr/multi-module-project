package com.memecommerce.memeemoji.app;

import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.supoort.MemeEmojiTargetSnapshot;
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
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiDraftRequest;
import com.memecommerce.memeemoji.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.usecase.response.ApproveMemeEmojiFinalResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ApproveMemeEmojiApplicationServiceImplV1
    implements ApproveMemeEmojiApplicationServiceV1{
  // 내부 BC
  private final MemeEmojiQueryServiceV1 memeEmojiQueryService;
  private final MemeEmojiCommandServiceV1 memeEmojiCommandService;
  private final MemeEmojiPolicies policies;

  // 외부 BC
  private final MemeQueryOutboundPortV1 memeQueryOutboundPort;
  private final EmojiQueryOutboundPortV1 emojiQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final MemeEmojiNotificationOrchestrator memeEmojiNotificationOrchestrator;

  @Override
  public ApproveMemeEmojiDraftResponse approveDraft(ApproveMemeEmojiDraftRequest request) {
    // 1) 요청 사용자의 신원과 대상 draft 엔티티를 조회
    UserIdentitySnapshot identity
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 밈/이모지/밈모지를 모두 검증 및 보유한 객체로 리턴
    MemeEmojiTargetSnapshot memeEmojiTargetSnapshot = getTargetSnapshot(request.getId());
    MemeEmoji before = memeEmojiTargetSnapshot.getMemeEmoji();

    // 3) draft 승인 정책 기준으로 역할과 상태를 검증
    boolean isAdmin = MemeEmojiRoleAuthorities.ADMIN.equals(identity.getRole());
    boolean isIllustrator = MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(identity.getRole());
    policies.approveDraft().validateCanApproveDraft(isAdmin, isIllustrator, before);

    // 4) 이번 승인 주체와 다음 상태를 계산
    MemeEmojiApprovalActor actor = resolveDraftApprovalActor(isAdmin, isIllustrator);
    MemeEmojiStatus nextStatus = resolveDraftApproveStatus(actor, before);

    // 5) command 로 승인 상태를 반영
    MemeEmoji after = memeEmojiCommandService.approveDraft(
        ApproveMemeEmojiDraftCommand.of(before.getId(), actor, before.getStatus(), nextStatus));

    // 6) 초안 심사 결과 알림은 승인 플로우가 최종 확정된 경우에만 생성자에게 전송
    //    - 두 심사자가 모두 승인해서 APPROVED 로 끝난 경우 승인 알림 전송
    //    - 한 명이라도 reject 해서 REJECTED 로 끝난 경우 반려 알림 전송
    //    - 중간 상태(DRAFT_ADMIN_APPROVED, DRAFT_ILLUSTRATOR_APPROVED) 에서는 알림을 보내지 않음
    memeEmojiNotificationOrchestrator.sendDraftDecisionNotification(
        identity,
        memeEmojiTargetSnapshot.getMemeSnapshot(),
        memeEmojiTargetSnapshot.getEmojiPackSnapshot(),
        after);

    // 7) 승인 결과를 응답 모델로 변환해 반환
    return ApproveMemeEmojiDraftResponse.from(after);
  }

  @Override
  public ApproveMemeEmojiFinalResponse approveFinal(ApproveMemeEmojiFinalRequest request) {
    // 1) 요청 사용자의 신원과 최종 승인 대상 엔티티를 조회
    UserIdentitySnapshot identity = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    MemeEmojiTargetSnapshot memeEmojiTargetSnapshot = getTargetSnapshot(request.getId());
    MemeEmoji before = memeEmojiTargetSnapshot.getMemeEmoji();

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
        memeEmojiTargetSnapshot.getMemeSnapshot(),
        memeEmojiTargetSnapshot.getEmojiPackSnapshot(),
        after);

    // 6) 승인 결과를 응답 모델로 변환해 반환
    return ApproveMemeEmojiFinalResponse.from(after);
  }

  private MemeEmojiApprovalActor resolveDraftApprovalActor(
      boolean isAdmin, boolean isIllustrator) {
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
          ? MemeEmojiStatus.DRAFT_APPROVED
          : MemeEmojiStatus.DRAFT_ADMIN_APPROVED;
    }

    // 2) ILLUSTRATOR 승인 시 admin 승인 여부를 기준으로 다음 상태를 계산
    if (MemeEmojiApprovalActor.ILLUSTRATOR.equals(actor)) {
      return Boolean.TRUE.equals(memeEmoji.getDraftApprovedByAdmin())
          ? MemeEmojiStatus.DRAFT_APPROVED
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

  private MemeEmojiTargetSnapshot getTargetSnapshot(String id) {
    MemeEmoji memeEmoji = memeEmojiQueryService.getById(id);
    MemeSnapshot memeSnapshot = memeQueryOutboundPort.getById(memeEmoji.getMemeId());
    EmojiPackSnapshot emojiPackSnapshot = emojiQueryOutboundPort.getById(memeEmoji.getEmojiId());

    return MemeEmojiTargetSnapshot.of(memeSnapshot, emojiPackSnapshot, memeEmoji);
  }
}

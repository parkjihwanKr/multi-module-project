package com.memecommerce.memeemoji.app;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.port.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;
import com.memecommerce.notifcation.domain.entity.NotificationAudienceType;
import com.memecommerce.notifcation.domain.entity.NotificationChannel;
import com.memecommerce.notifcation.domain.entity.NotificationSeverity;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendMemeEmojiCommissionCommand;
import com.memecommerce.notifcation.port.usecase.snapshot.NotificationSnapshot;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class MemeEmojiNotificationOrchestrator {

  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  public void sendCreateDraftNotifications(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack
  ) {
    // 1) 이모지 소유자에게 커미션 요청 알림을 시도
    try {
      sendEmojiOwnerCommissionRequestNotification(
          requester, memeSnapshot, emojiPackSnapshot, memeEmojiPack);
    } catch (Exception e) {
      log.warn("Failed to send emoji owner commission notification. memeEmojiId={}", memeEmojiPack.getId(), e);
    }

    // 2) 관리자에게 검토 요청 알림을 시도
    try {
      sendAdminMemeEmojiCommissionNotification(
          requester, memeSnapshot, emojiPackSnapshot, memeEmojiPack);
    } catch (Exception e) {
      log.warn("Failed to send admin meme-emoji commission notification. memeEmojiId={}", memeEmojiPack.getId(), e);
    }
  }

  public void sendDraftDecisionNotification(
      UserIdentitySnapshot requester, MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot, ApproveMemeEmojiTxnResult approveResult) {
    if (!isDraftTerminalStatus(approveResult.getStatus())) return;

    try {
      sendNotification(
          approveResult.getOwnerSub(),
          requester,
          memeSnapshot,
          emojiPackSnapshot,
          approveResult,
          NotificationAudienceType.USER,
          resolveDraftDecisionTitle(approveResult.getStatus()),
          resolveDraftDecisionMessage(approveResult),
          "MEME_EMOJI_DRAFT_DECISION",
          "meme-emoji:draft-decision:" + approveResult.getId() + ":" + approveResult.getStatus().getCode());
    } catch (Exception e) {
      log.warn("Failed to send draft decision notification. memeEmojiId={}", approveResult.getId(), e);
    }
  }

  public void sendFinalProposalCreatedNotification(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack
  ) {
    try {
      sendNotification(
          memeEmojiPack.getOwnerSub(),
          requester,
          memeSnapshot,
          emojiPackSnapshot,
          memeEmojiPack,
          NotificationAudienceType.USER,
          "밈모지 최종안 도착",
          "\"" + memeEmojiPack.getName() + "\" 최종안 이미지가 등록되었습니다. 최종 승인 여부를 확인해주세요.",
          "MEME_EMOJI_FINAL_PROPOSAL_CREATED",
          "meme-emoji:final-proposal:" + memeEmojiPack.getId() + ":" + memeEmojiPack.getUpdatedAt().toEpochMilli());
    } catch (Exception e) {
      log.warn("Failed to send final proposal notification. memeEmojiId={}", memeEmojiPack.getId(), e);
    }
  }

  public void sendFinalDecisionNotification(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack
  ) {
    if (!isFinalTerminalStatus(memeEmojiPack.getStatus())) {
      return;
    }

    try {
      sendNotification(
          emojiPackSnapshot.getOwnerSub(),
          requester,
          memeSnapshot,
          emojiPackSnapshot,
          memeEmojiPack,
          NotificationAudienceType.OWNER,
          resolveFinalDecisionTitle(memeEmojiPack.getStatus()),
          resolveFinalDecisionMessage(memeEmojiPack),
          "MEME_EMOJI_FINAL_DECISION",
          "meme-emoji:final-decision:" + memeEmojiPack.getId() + ":" + memeEmojiPack.getStatus().getCode());
    } catch (Exception e) {
      log.warn("Failed to send final decision notification. memeEmojiId={}", memeEmojiPack.getId(), e);
    }
  }

  private void sendEmojiOwnerCommissionRequestNotification(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack
  ) {
    // 1) 이모지 소유자 수신자를 확인
    String recipientSub = emojiPackSnapshot.getOwnerSub();
    if (recipientSub == null || recipientSub.isBlank()) {
      return;
    }

    // 2) 커미션 작업 요청 알림을 생성/발송
    NotificationSnapshot notificationSnapshot =
        notificationCommandOutboundPort.sendMemeEmojiCommission(
            SendMemeEmojiCommissionCommand.builder()
                .recipientSub(recipientSub)
                .senderSub(requester.getSub())
                .memeEmojiId(memeEmojiPack.getId())
                .memeId(memeSnapshot.getId())
                .memeName(memeSnapshot.getName())
                .emojiId(emojiPackSnapshot.getId())
                .emojiName(emojiPackSnapshot.getName())
                .memeEmojiName(memeEmojiPack.getName())
                .audienceType(NotificationAudienceType.OWNER)
                .senderAudienceType(resolveSenderAudienceType(requester))
                .channel(NotificationChannel.IN_APP)
                .severity(NotificationSeverity.NORMAL)
                .title("밈모지 커미션 작업 요청")
                .message("이모지 \"" + emojiPackSnapshot.getName() + "\" 로 밈모지 \"" + memeEmojiPack.getName()
                    + "\" 초안 작업 요청이 생성되었습니다.")
                .templateCode("MEME_EMOJI_OWNER_COMMISSION_REQUEST")
                .dedupeKey("meme-emoji:owner:" + memeEmojiPack.getId() + ":" + recipientSub)
                .payloadJson(buildPayloadJson(memeEmojiPack.getId(), memeSnapshot.getId(), emojiPackSnapshot.getId()))
                .build());

    // 3) 발송 결과를 로그로 남김
    if (notificationSnapshot != null) {
      log.info("Sent emoji owner commission notification. notificationId={}, memeEmojiId={}, recipientSub={}",
          notificationSnapshot.getId(), memeEmojiPack.getId(), recipientSub);
    }
  }

  private void sendAdminMemeEmojiCommissionNotification(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack
  ) {
    // 1) 관리자 담당자를 조회
    UserIdentitySnapshot admin = userQueryOutboundPort.getAdmin();
    if (admin == null || admin.getSub() == null || admin.getSub().isBlank()) {
      return;
    }

    if (admin.getSub().equals(emojiPackSnapshot.getOwnerSub())) {
      return;
    }

    // 2) 관리자 검토 요청 알림을 생성/발송
    NotificationSnapshot notificationSnapshot =
        notificationCommandOutboundPort.sendMemeEmojiCommission(
            SendMemeEmojiCommissionCommand.builder()
                .recipientSub(admin.getSub())
                .senderSub(requester.getSub())
                .memeEmojiId(memeEmojiPack.getId())
                .memeId(memeSnapshot.getId())
                .memeName(memeSnapshot.getName())
                .emojiId(emojiPackSnapshot.getId())
                .emojiName(emojiPackSnapshot.getName())
                .memeEmojiName(memeEmojiPack.getName())
                .audienceType(NotificationAudienceType.ADMIN)
                .senderAudienceType(resolveSenderAudienceType(requester))
                .channel(NotificationChannel.IN_APP)
                .severity(NotificationSeverity.NORMAL)
                .title("밈모지 드래프트 검토 요청")
                .message("밈 \"" + memeSnapshot.getName() + "\" 과 이모지 \"" + emojiPackSnapshot.getName()
                    + "\" 로 밈모지 \"" + memeEmojiPack.getName() + "\" 초안이 생성되어 관리자 검토가 필요합니다.")
                .templateCode("MEME_EMOJI_ADMIN_COMMISSION_REVIEW")
                .dedupeKey("meme-emoji:admin:" + memeEmojiPack.getId() + ":" + admin.getSub())
                .payloadJson(buildPayloadJson(memeEmojiPack.getId(), memeSnapshot.getId(), emojiPackSnapshot.getId()))
                .build());

    // 3) 발송 결과를 로그로 남김
    if (notificationSnapshot != null) {
      log.info("Sent admin meme-emoji commission notification. notificationId={}, memeEmojiId={}, adminSub={}",
          notificationSnapshot.getId(), memeEmojiPack.getId(), admin.getSub());
    }
  }

  private void sendNotification(
      String recipientSub,
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      ApproveMemeEmojiTxnResult approveResult,
      NotificationAudienceType audienceType,
      String title,
      String message,
      String templateCode,
      String dedupeKey
  ) {
    if (recipientSub == null || recipientSub.isBlank()) {
      return;
    }

    NotificationSnapshot notificationSnapshot =
        notificationCommandOutboundPort.sendMemeEmojiCommission(
            SendMemeEmojiCommissionCommand.builder()
                .recipientSub(recipientSub)
                .senderSub(requester.getSub())
                .memeEmojiId(approveResult.getId())
                .memeId(memeSnapshot.getId())
                .memeName(memeSnapshot.getName())
                .emojiId(emojiPackSnapshot.getId())
                .emojiName(emojiPackSnapshot.getName())
                .memeEmojiName(approveResult.getName())
                .audienceType(audienceType)
                .senderAudienceType(resolveSenderAudienceType(requester))
                .channel(NotificationChannel.IN_APP)
                .severity(NotificationSeverity.NORMAL)
                .title(title)
                .message(message)
                .templateCode(templateCode)
                .dedupeKey(dedupeKey)
                .payloadJson(buildPayloadJson(approveResult.getId(), memeSnapshot.getId(), emojiPackSnapshot.getId()))
                .build());

    if (notificationSnapshot != null) {
      log.info("Sent meme-emoji notification. notificationId={}, memeEmojiId={}, recipientSub={}, templateCode={}",
          notificationSnapshot.getId(), approveResult.getId(), recipientSub, templateCode);
    }
  }

  private void sendNotification(
      String recipientSub,
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack,
      NotificationAudienceType audienceType,
      String title,
      String message,
      String templateCode,
      String dedupeKey
  ) {
    if (recipientSub == null || recipientSub.isBlank()) {
      return;
    }

    NotificationSnapshot notificationSnapshot =
        notificationCommandOutboundPort.sendMemeEmojiCommission(
            SendMemeEmojiCommissionCommand.builder()
                .recipientSub(recipientSub)
                .senderSub(requester.getSub())
                .memeEmojiId(memeEmojiPack.getId())
                .memeId(memeSnapshot.getId())
                .memeName(memeSnapshot.getName())
                .emojiId(emojiPackSnapshot.getId())
                .emojiName(emojiPackSnapshot.getName())
                .memeEmojiName(memeEmojiPack.getName())
                .audienceType(audienceType)
                .senderAudienceType(resolveSenderAudienceType(requester))
                .channel(NotificationChannel.IN_APP)
                .severity(NotificationSeverity.NORMAL)
                .title(title)
                .message(message)
                .templateCode(templateCode)
                .dedupeKey(dedupeKey)
                .payloadJson(buildPayloadJson(memeEmojiPack.getId(), memeSnapshot.getId(), emojiPackSnapshot.getId()))
                .build());

    if (notificationSnapshot != null) {
      log.info("Sent meme-emoji notification. notificationId={}, memeEmojiId={}, recipientSub={}, templateCode={}",
          notificationSnapshot.getId(), memeEmojiPack.getId(), recipientSub, templateCode);
    }
  }

  private boolean isDraftTerminalStatus(MemeEmojiPackStatus status) {
    return MemeEmojiPackStatus.DRAFT_APPROVED.equals(status) || MemeEmojiPackStatus.isRejected(status);
  }

  private boolean isFinalTerminalStatus(MemeEmojiPackStatus status) {
    return MemeEmojiPackStatus.ACTIVE.equals(status) || MemeEmojiPackStatus.isRejected(status);
  }

  private String resolveDraftDecisionTitle(MemeEmojiPackStatus status) {
    return MemeEmojiPackStatus.DRAFT_APPROVED.equals(status)
        ? "밈모지 초안 승인 완료"
        : "밈모지 초안 반려";
  }

  private String resolveDraftDecisionMessage(ApproveMemeEmojiTxnResult approveResult) {
    if (MemeEmojiPackStatus.DRAFT_APPROVED.equals(approveResult.getStatus()))
      return "\"" + approveResult.getName() + "\" 초안이 최종안 제작 단계로 승인되었습니다.";

    return "\"" + approveResult.getName() + "\" 초안이 반려되었습니다.";
  }

  private String resolveFinalDecisionTitle(MemeEmojiPackStatus status) {
    return MemeEmojiPackStatus.ACTIVE.equals(status)
        ? "밈모지 최종안 승인 완료"
        : "밈모지 최종안 반려";
  }

  private String resolveFinalDecisionMessage(MemeEmojiPack memeEmojiPack) {
    if (MemeEmojiPackStatus.ACTIVE.equals(memeEmojiPack.getStatus())) {
      return "\"" + memeEmojiPack.getName() + "\" 최종안이 승인되어 밈모지 생성이 완료되었습니다.";
    }

    MemeEmojiPackCancelReason reason = memeEmojiPack.getReason();
    String suffix = reason == null ? "" : " 반려 사유: " + reason.getCode();
    return "\"" + memeEmojiPack.getName() + "\" 최종안이 반려되었습니다." + suffix;
  }

  private NotificationAudienceType resolveSenderAudienceType(UserIdentitySnapshot requester) {
    // 1) 요청자 정보가 부족하면 기본 USER 로 처리
    if (requester == null || requester.getRole() == null) {
      return NotificationAudienceType.USER;
    }

    // 2) ADMIN 여부에 따라 발신 audienceType 을 계산
    return MemeEmojiRoleAuthorities.ADMIN.equals(requester.getRole())
        ? NotificationAudienceType.ADMIN
        : NotificationAudienceType.USER;
  }

  private String buildPayloadJson(
      String id, String memeId, String emojiId) {
    // 알림 payload 에서 후속 조회가 가능하도록 최소 식별자만 json 으로 구성
    return "{\"memeEmojiId\":\"" + id
        + "\",\"memeId\":\"" + memeId
        + "\",\"emojiId\":\"" + emojiId
        + "\"}";
  }
}

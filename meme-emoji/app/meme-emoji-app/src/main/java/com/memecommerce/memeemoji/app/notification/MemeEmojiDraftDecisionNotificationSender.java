package com.memecommerce.memeemoji.app.notification;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.MemeEmojiNotificationSender;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;
import com.memecommerce.memeemoji.port.usecase.result.RejectMemeEmojiTxnResult;
import com.memecommerce.notifcation.domain.entity.NotificationAudienceType;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
class MemeEmojiDraftDecisionNotificationSender {

  private final MemeEmojiNotificationSender sender;

  void send(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      ApproveMemeEmojiTxnResult approveResult) {
    if (!isDraftTerminalStatus(approveResult.getStatus())) return;

    try {
      sender.send(
          approveResult.getOwnerSub(),
          requester,
          memeSnapshot,
          emojiPackSnapshot,
          approveResult.getId(),
          approveResult.getName(),
          NotificationAudienceType.USER,
          resolveTitle(approveResult.getStatus()),
          "\"" + approveResult.getName() + "\" draft was approved.",
          "MEME_EMOJI_DRAFT_DECISION",
          "meme-emoji:draft-decision:" + approveResult.getId() + ":" + approveResult.getStatus().getCode());
    } catch (Exception e) {
      log.warn("Failed to send draft decision notification. memeEmojiId={}", approveResult.getId(), e);
    }
  }

  void send(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      RejectMemeEmojiTxnResult rejectResult) {
    if (!isDraftTerminalStatus(rejectResult.getStatus())) return;

    try {
      sender.send(
          rejectResult.getOwnerSub(),
          requester,
          memeSnapshot,
          emojiPackSnapshot,
          rejectResult.getId(),
          rejectResult.getName(),
          NotificationAudienceType.USER,
          resolveTitle(rejectResult.getStatus()),
          "\"" + rejectResult.getName() + "\" draft was rejected. Reason: "
              + rejectResult.getRejectReasonDetails(),
          "MEME_EMOJI_DRAFT_DECISION",
          "meme-emoji:draft-decision:" + rejectResult.getId() + ":" + rejectResult.getStatus().getCode());
    } catch (Exception e) {
      log.warn("Failed to send draft decision notification. memeEmojiId={}", rejectResult.getId(), e);
    }
  }

  private boolean isDraftTerminalStatus(MemeEmojiPackStatus status) {
    return MemeEmojiPackStatus.DRAFT_APPROVED.equals(status) || MemeEmojiPackStatus.isRejected(status);
  }

  private String resolveTitle(MemeEmojiPackStatus status) {
    return MemeEmojiPackStatus.DRAFT_APPROVED.equals(status)
        ? "Meme emoji draft approved"
        : "Meme emoji draft rejected";
  }
}

package com.memecommerce.memeemoji.app.notification;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.MemeEmojiNotificationSender;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.notifcation.domain.entity.NotificationAudienceType;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
class MemeEmojiFinalDecisionNotificationSender {

  private final MemeEmojiNotificationSender sender;

  void sendProposalCreated(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack) {
    try {
      sender.send(
          memeEmojiPack.getOwnerSub(),
          requester,
          memeSnapshot,
          emojiPackSnapshot,
          memeEmojiPack.getId(),
          memeEmojiPack.getName(),
          NotificationAudienceType.USER,
          "Meme emoji final proposal created",
          "A final meme emoji image was submitted for review.",
          "MEME_EMOJI_FINAL_PROPOSAL_CREATED",
          "meme-emoji:final-proposal:" + memeEmojiPack.getId() + ":" + memeEmojiPack.getUpdatedAt().toEpochMilli());
    } catch (Exception e) {
      log.warn("Failed to send final proposal notification. memeEmojiId={}", memeEmojiPack.getId(), e);
    }
  }

  void sendDecision(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack) {
    if (!isFinalTerminalStatus(memeEmojiPack.getStatus())) {
      return;
    }

    try {
      sender.send(
          emojiPackSnapshot.getOwnerSub(),
          requester,
          memeSnapshot,
          emojiPackSnapshot,
          memeEmojiPack.getId(),
          memeEmojiPack.getName(),
          NotificationAudienceType.OWNER,
          resolveTitle(memeEmojiPack.getStatus()),
          resolveMessage(memeEmojiPack),
          "MEME_EMOJI_FINAL_DECISION",
          "meme-emoji:final-decision:" + memeEmojiPack.getId() + ":" + memeEmojiPack.getStatus().getCode());
    } catch (Exception e) {
      log.warn("Failed to send final decision notification. memeEmojiId={}", memeEmojiPack.getId(), e);
    }
  }

  private boolean isFinalTerminalStatus(MemeEmojiPackStatus status) {
    return MemeEmojiPackStatus.ACTIVE.equals(status) || MemeEmojiPackStatus.isRejected(status);
  }

  private String resolveTitle(MemeEmojiPackStatus status) {
    return MemeEmojiPackStatus.ACTIVE.equals(status)
        ? "Meme emoji final approved"
        : "Meme emoji final rejected";
  }

  private String resolveMessage(MemeEmojiPack memeEmojiPack) {
    if (MemeEmojiPackStatus.ACTIVE.equals(memeEmojiPack.getStatus())) {
      return "\"" + memeEmojiPack.getName() + "\" final image was approved.";
    }

    MemeEmojiPackCancelReason reason = memeEmojiPack.getReason();
    String suffix = reason == null ? "" : " Reason: " + reason.getCode();
    return "\"" + memeEmojiPack.getName() + "\" final image was rejected." + suffix;
  }
}

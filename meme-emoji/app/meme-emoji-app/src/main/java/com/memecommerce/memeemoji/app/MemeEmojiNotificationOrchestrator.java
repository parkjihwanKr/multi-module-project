package com.memecommerce.memeemoji.app;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.notification.MemeEmojiCreateDraftNotificationSender;
import com.memecommerce.memeemoji.app.notification.MemeEmojiDraftDecisionNotificationSender;
import com.memecommerce.memeemoji.app.notification.MemeEmojiFinalDecisionNotificationSender;
import com.memecommerce.memeemoji.app.notification.MemeEmojiNotificationSender;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;
import com.memecommerce.memeemoji.port.usecase.result.RejectMemeEmojiTxnResult;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public class MemeEmojiNotificationOrchestrator {

  private final MemeEmojiCreateDraftNotificationSender createDraftSender;
  private final MemeEmojiDraftDecisionNotificationSender draftDecisionSender;
  private final MemeEmojiFinalDecisionNotificationSender finalDecisionSender;

  public MemeEmojiNotificationOrchestrator(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
    MemeEmojiNotificationSender sender =
        new MemeEmojiNotificationSender(notificationCommandOutboundPort);
    this.createDraftSender =
        new MemeEmojiCreateDraftNotificationSender(userQueryOutboundPort, sender);
    this.draftDecisionSender = new MemeEmojiDraftDecisionNotificationSender(sender);
    this.finalDecisionSender = new MemeEmojiFinalDecisionNotificationSender(sender);
  }

  public void sendCreateDraftNotifications(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack) {
    createDraftSender.send(requester, memeSnapshot, emojiPackSnapshot, memeEmojiPack);
  }

  public void sendDraftDecisionNotification(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      ApproveMemeEmojiTxnResult approveResult) {
    draftDecisionSender.send(requester, memeSnapshot, emojiPackSnapshot, approveResult);
  }

  public void sendDraftDecisionNotification(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      RejectMemeEmojiTxnResult rejectResult) {
    draftDecisionSender.send(requester, memeSnapshot, emojiPackSnapshot, rejectResult);
  }

  public void sendFinalProposalCreatedNotification(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack) {
    finalDecisionSender.sendProposalCreated(requester, memeSnapshot, emojiPackSnapshot, memeEmojiPack);
  }

  public void sendFinalDecisionNotification(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPack memeEmojiPack) {
    finalDecisionSender.sendDecision(requester, memeSnapshot, emojiPackSnapshot, memeEmojiPack);
  }

  public void sendFinalDecisionNotification(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      ApproveMemeEmojiTxnResult approveResult) {
    finalDecisionSender.sendDecision(requester, memeSnapshot, emojiPackSnapshot, approveResult);
  }

  public void sendFinalDecisionNotification(
      UserIdentitySnapshot requester,
      MemeSnapshot memeSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      RejectMemeEmojiTxnResult rejectResult) {
    finalDecisionSender.sendDecision(requester, memeSnapshot, emojiPackSnapshot, rejectResult);
  }
}

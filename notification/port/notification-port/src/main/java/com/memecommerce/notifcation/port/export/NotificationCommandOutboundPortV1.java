package com.memecommerce.notifcation.port.export;

import com.memecommerce.notifcation.port.usecase.command.SendMemeEmojiCommissionCommand;
import com.memecommerce.notifcation.port.usecase.command.SendBroadcastCommand;
import com.memecommerce.notifcation.port.usecase.command.SendEmojiPackCommand;
import com.memecommerce.notifcation.port.usecase.command.SendOrderCommand;
import com.memecommerce.notifcation.port.usecase.command.SendProductDraftCommand;
import com.memecommerce.notifcation.port.usecase.command.SendProductStatusCommand;
import com.memecommerce.notifcation.port.usecase.command.SendPromotionCommand;
import com.memecommerce.notifcation.port.usecase.command.SendPromotionDraftCommand;
import com.memecommerce.notifcation.port.usecase.snapshot.NotificationSnapshot;

public interface NotificationCommandOutboundPortV1 {
  NotificationSnapshot sendMemeEmojiCommission(SendMemeEmojiCommissionCommand command);
  NotificationSnapshot sendEmojiPack(SendEmojiPackCommand command);
  NotificationSnapshot sendBroadcast(SendBroadcastCommand command);
  NotificationSnapshot sendProductDraft(SendProductDraftCommand command);
  NotificationSnapshot sendProductStatus(SendProductStatusCommand command);
  NotificationSnapshot sendPromotionDraft(SendPromotionDraftCommand command);
  NotificationSnapshot sendPromotionPaymentFailure(SendPromotionCommand command);
  NotificationSnapshot sendOrderPaymentFailure(SendOrderCommand command);
  NotificationSnapshot sendPromotionStart(SendPromotionCommand command);
  NotificationSnapshot sendPromotionEnd(SendPromotionCommand command);
}

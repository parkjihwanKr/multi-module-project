package com.memecommerce.notification.port.export;

import com.memecommerce.notification.port.usecase.command.SendMemeEmojiCommissionCommand;
import com.memecommerce.notification.port.usecase.command.SendBroadcastCommand;
import com.memecommerce.notification.port.usecase.command.SendEmojiPackCommand;
import com.memecommerce.notification.port.usecase.command.SendOrderCommand;
import com.memecommerce.notification.port.usecase.command.SendProductDraftCommand;
import com.memecommerce.notification.port.usecase.command.SendProductStatusCommand;
import com.memecommerce.notification.port.usecase.command.SendPromotionCommand;
import com.memecommerce.notification.port.usecase.command.SendPromotionDraftCommand;
import com.memecommerce.notification.port.usecase.snapshot.NotificationSnapshot;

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

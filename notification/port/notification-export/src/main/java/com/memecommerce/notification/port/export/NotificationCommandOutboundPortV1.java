package com.memecommerce.notification.port.export;

import com.memecommerce.notification.port.usecase.command.SendBroadcastCommand;
import com.memecommerce.notification.port.usecase.command.SendEmojiDraftCommand;
import com.memecommerce.notification.port.usecase.command.SendEmojiPackCommand;
import com.memecommerce.notification.port.usecase.command.SendMemeEmojiCommissionCommand;
import com.memecommerce.notification.port.usecase.command.SendMemeEmojiFinalSubmissionCommand;
import com.memecommerce.notification.port.usecase.command.SendNotificationCommand;
import com.memecommerce.notification.port.usecase.command.SendOrderCommand;
import com.memecommerce.notification.port.usecase.command.SendProductDraftCommand;
import com.memecommerce.notification.port.usecase.command.SendProductStatusCommand;
import com.memecommerce.notification.port.usecase.command.SendPromotionCommand;
import com.memecommerce.notification.port.usecase.command.SendPromotionDraftCommand;
import com.memecommerce.notification.port.usecase.command.SendRoleProofFilesCommand;
import com.memecommerce.notification.port.usecase.snapshot.NotificationSnapshot;

public interface NotificationCommandOutboundPortV1 {
   NotificationSnapshot send(SendNotificationCommand var1);

   NotificationSnapshot sendMemeEmojiCommission(SendMemeEmojiCommissionCommand var1);

   NotificationSnapshot sendEmojiPack(SendEmojiPackCommand var1);

   NotificationSnapshot sendEmojiDraft(SendEmojiDraftCommand var1);

   NotificationSnapshot sendRoleProofFiles(SendRoleProofFilesCommand var1);

   NotificationSnapshot sendMemeEmojiFinalSubmission(SendMemeEmojiFinalSubmissionCommand var1);

   NotificationSnapshot sendBroadcast(SendBroadcastCommand var1);

   NotificationSnapshot sendProductDraft(SendProductDraftCommand var1);

   NotificationSnapshot sendProductStatus(SendProductStatusCommand var1);

   NotificationSnapshot sendPromotionDraft(SendPromotionDraftCommand var1);

   NotificationSnapshot sendPromotionPaymentFailure(SendPromotionCommand var1);

   NotificationSnapshot sendOrderPaymentFailure(SendOrderCommand var1);

   NotificationSnapshot sendPromotionStart(SendPromotionCommand var1);

   NotificationSnapshot sendPromotionEnd(SendPromotionCommand var1);
}

package com.memecommerce.user.app;

import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.usecase.command.user.PatchRoleProofFilesOwnerNicknameCommand;
import com.memecommerce.emoji.port.export.service.EmojiCommandOutboundPortV1;
import com.memecommerce.emoji.port.export.usecase.command.PatchEmojiPackOwnerNicknameCommand;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiCommandOutboundPortV1;
import com.memecommerce.memeemoji.port.export.usecase.command.PatchMemeEmojiPackOwnerNicknameCommand;
import com.memecommerce.order.port.export.service.OrderCommandOutboundPortV1;
import com.memecommerce.order.port.export.usecase.command.PatchItemOwnerNicknameCommand;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.usecase.command.PatchProductOwnerNicknameCommand;
import com.memecommerce.promotion.port.export.service.PromotionCommandOutboundPortV1;
import com.memecommerce.promotion.port.export.usecase.command.PatchPromotionOwnerNicknameCommand;
import com.memecommerce.user.contract.app.UserConsumerEventApplicationServiceV1;
import com.memecommerce.user.contract.usecase.message.UserConsumerEventQueueMessage;
import com.memecommerce.user.port.consumer.event.service.UserConsumerEventServiceV1;
import com.memecommerce.user.port.consumer.event.usecase.command.UserConsumerEventCommandQueueMessage;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserConsumerEventApplicationServiceImplV1
    implements UserConsumerEventApplicationServiceV1 {

  private final UserConsumerEventServiceV1 service;
  private final FileOutboundPortV1 fileOutboundPort;
  private final ProductCommandOutboundPortV1 productCommandOutboundPort;
  private final OrderCommandOutboundPortV1 orderCommandOutboundPort;
  private final PaymentOutboundPortV1 paymentOutboundPort;
  private final PromotionCommandOutboundPortV1 promotionCommandOutboundPort;
  private final EmojiCommandOutboundPortV1 emojiCommandOutboundPort;
  private final MemeEmojiCommandOutboundPortV1 memeEmojiCommandOutboundPort;

  @Override
  public void consume(UserConsumerEventQueueMessage message) {
    UserConsumerEventCommandQueueMessage command = toCommand(message);

    switch (command.eventType()) {
      case "TOUCH_LOGIN" -> service.touchLogin(command);
      case "PATCH_NICKNAME" -> {
        fileOutboundPort.patchRoleProofFilesOwnerNickname(
            PatchRoleProofFilesOwnerNicknameCommand.of(
                command.userSub(),
                command.ownerNickname()));
        productCommandOutboundPort.patchOwnerNickname(
            PatchProductOwnerNicknameCommand.of(
                command.userSub(), command.ownerNickname()));
        orderCommandOutboundPort.patchItemOwnerNickname(
            PatchItemOwnerNicknameCommand.of(
                command.userSub(), command.ownerNickname()));
        promotionCommandOutboundPort.patchOwnerNickname(
            PatchPromotionOwnerNicknameCommand.of(
                command.userSub(), command.ownerNickname()));
        emojiCommandOutboundPort.patchOwnerNickname(
            PatchEmojiPackOwnerNicknameCommand.of(
                command.userSub(), command.ownerNickname()));
        memeEmojiCommandOutboundPort.patchOwnerNickname(
            PatchMemeEmojiPackOwnerNicknameCommand.of(
                command.userSub(), command.ownerNickname()));
      }
      default -> throw new IllegalArgumentException(
          "Unsupported user event type: " + command.eventType());
    }
  }

  private static UserConsumerEventCommandQueueMessage toCommand(
      UserConsumerEventQueueMessage message) {
    if (message == null) {
      throw new IllegalArgumentException("message is required");
    }

    return UserConsumerEventCommandQueueMessage.of(
        message.eventType(),
        message.outboxId(),
        message.userId(),
        message.userSub(),
        message.pubId(),
        message.ownerNickname());
  }
}

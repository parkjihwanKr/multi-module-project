package com.memecommerce.product.app.notification;

import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.usecase.command.SendProductStatusCommand;
import com.memecommerce.product.domain.entity.Product;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductStatusNotificationSender {

  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  public void approved(Product product, String adminSub, String productId) {
    sendQuietly(
        SendProductStatusCommand.approved(
            product.getUserSub(),
            adminSub,
            productId,
            product.getName(),
            product.getOwnerNickname()));
  }

  public void rejected(Product product, String adminSub, String productId) {
    sendQuietly(
        SendProductStatusCommand.rejected(
            product.getUserSub(),
            adminSub,
            productId,
            product.getName(),
            product.getOwnerNickname()));
  }

  public void softDeleted(Product product, String actorSub, String productId) {
    sendQuietly(
        SendProductStatusCommand.softDeleted(
            actorSub,
            actorSub,
            productId,
            product.getName(),
            product.getOwnerNickname()));
  }

  public void restored(Product product, String actorSub, String productId) {
    sendQuietly(
        SendProductStatusCommand.restored(
            actorSub,
            actorSub,
            productId,
            product.getName(),
            product.getOwnerNickname()));
  }

  private void sendQuietly(SendProductStatusCommand command) {
    try {
      notificationCommandOutboundPort.sendProductStatus(command);
    } catch (RuntimeException ignore) {
      // 상태 변경은 이미 반영되었고, 알림 실패는 바깥 경계에서 모니터링한다.
    }
  }
}
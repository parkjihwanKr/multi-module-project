package com.memecommerce.product.app.notification;

import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import com.memecommerce.product.domain.entity.Product;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductStatusNotificationSender {

  private static final String CATEGORY_PRODUCT_STATUS = "PRODUCT_STATUS";
  private static final String EVENT_TYPE_PRODUCT_APPROVED = "PRODUCT_APPROVED";
  private static final String EVENT_TYPE_PRODUCT_REJECTED = "PRODUCT_REJECTED";
  private static final String EVENT_TYPE_PRODUCT_SOFT_DELETED = "PRODUCT_SOFT_DELETED";
  private static final String EVENT_TYPE_PRODUCT_RESTORED = "PRODUCT_RESTORED";

  private final NotificationOutboundPortV1 notificationOutboundPort;

  public void approved(Product product, String adminSub, String productId) {
    sendQuietly(
        product,
        adminSub,
        productId,
        EVENT_TYPE_PRODUCT_APPROVED,
        "Product approved",
        product.getOwnerNickname() + "'s product '" + product.getName() + "' was approved.");
  }

  public void rejected(Product product, String adminSub, String productId) {
    sendQuietly(
        product,
        adminSub,
        productId,
        EVENT_TYPE_PRODUCT_REJECTED,
        "Product rejected",
        product.getOwnerNickname() + "'s product '" + product.getName() + "' was rejected.");
  }

  public void softDeleted(Product product, String actorSub, String productId) {
    sendQuietly(
        product,
        actorSub,
        productId,
        EVENT_TYPE_PRODUCT_SOFT_DELETED,
        "Product hidden",
        product.getOwnerNickname() + "'s product '" + product.getName() + "' was hidden.");
  }

  public void restored(Product product, String actorSub, String productId) {
    sendQuietly(
        product,
        actorSub,
        productId,
        EVENT_TYPE_PRODUCT_RESTORED,
        "Product restored",
        product.getOwnerNickname() + "'s product '" + product.getName() + "' was restored.");
  }

  private void sendQuietly(
      Product product,
      String senderSub,
      String productId,
      String eventType,
      String title,
      String message) {
    try {
      notificationOutboundPort.createOutbox(
          CreateNotificationOutboxCommand.productStatus(
              product.getUserSub(),
              senderSub,
              productId,
              product.getName(),
              product.getOwnerNickname(),
              eventType,
              CATEGORY_PRODUCT_STATUS,
              title,
              message));
    } catch (RuntimeException ignore) {
      // 상태 변경은 이미 반영되었고, 알림 실패는 바깥 경계에서 모니터링한다.
    }
  }
}

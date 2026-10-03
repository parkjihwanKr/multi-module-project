package com.memecommerce.order.app.cancel;

import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import com.memecommerce.order.contract.app.SellerCancelProductOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.SellerCancelProductOrderRequest;
import com.memecommerce.order.contract.usecase.response.CancelOrderResponse;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.query.service.OrderQueryServiceV1;
import com.memecommerce.order.port.refund.service.RefundOrderServiceV1;
import com.memecommerce.order.port.refund.usecase.command.RefundSyncOrderCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SellerCancelProductOrderApplicationServiceImplV1
    implements SellerCancelProductOrderApplicationServiceV1 {
  private static final String SELLER_CANCELLED_EVENT = "ORDER_SELLER_CANCELLED";
  private static final String ADMIN_TARGET_KEY = "ADMIN";

  private final OrderQueryServiceV1 orderQueryService;
  private final RefundOrderServiceV1 refundOrderService;
  private final NotificationOutboundPortV1 notificationOutboundPort;

  @Override
  public CancelOrderResponse cancel(SellerCancelProductOrderRequest request) {
    // 1) ROLE_SELLER 권한과 주문 소유권을 검증한다.
    if (!request.getRole().equals("ROLE_SELLER") && !request.getRole().equals("SELLER"))
      throw new OrderCustomException(OrderExceptionCode.UNAUTHORIZED);
    Order order = orderQueryService.getById(request.getOrderId());
    validateSellerProductOrder(request, order);

    // 2) 판매자 재고 부족 취소는 출고 전 결제 완료 주문에서만 환불 처리한다.
    if (order.getStatus() != OrderStatus.PAID) {
      throw new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);
    }
    String refundIdempotencyKey =
        OrderAssert.normalizeRefundingIdempotencyKey(request.getIdempotencyKey());
    Order result =
        refundOrderService.refund(
            RefundSyncOrderCommand.of(
                order.getOrderedSub(),
                order.getId(),
                order.getOrderType().getCode(),
                order.getTargetId(),
                order.getQuantity(),
                refundIdempotencyKey,
                order.getVer(),
                request.getReasonCode()));

    // 4) 주문 상태 변경이 확정된 뒤 구매자와 관리자에게 각각 알림 outbox를 적재한다.
    publishNotifications(request, result);
    return toResponse(result);
  }

  private void validateSellerProductOrder(SellerCancelProductOrderRequest request, Order order) {
    if (order.getOrderType() != OrderType.PRODUCT) {
      throw new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);
    }
    if (!request.getSellerSub().equals(order.getItemOwnerSub())) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    }
  }

  private void publishNotifications(SellerCancelProductOrderRequest request, Order order) {
    notificationOutboundPort.createOutbox(
        notificationCommand(
            order, request, NotificationAudienceType.USER, order.getOrderedSub(), "buyer"));
    notificationOutboundPort.createOutbox(
        notificationCommand(
            order, request, NotificationAudienceType.ADMIN, ADMIN_TARGET_KEY, "admin"));
  }

  private CreateNotificationOutboxCommand notificationCommand(
      Order order,
      SellerCancelProductOrderRequest request,
      NotificationAudienceType audienceType,
      String targetKey,
      String recipientType) {
    String metadataJson =
        String.format(
            "{\"orderId\":\"%s\",\"productId\":\"%s\",\"sellerSub\":\"%s\",\"reasonCode\":\"%s\",\"reason\":\"%s\"}",
            escape(order.getId()),
            escape(order.getTargetId()),
            escape(request.getSellerSub()),
            escape(request.getReasonCode()),
            escape(request.getReason()));
    String payloadJson =
        String.format(
            "{\"orderId\":\"%s\",\"eventType\":\"%s\"}",
            escape(order.getId()), SELLER_CANCELLED_EVENT);
    String idempotencyKey =
        "seller-cancel:" + order.getId() + ":" + recipientType + ":" + request.getIdempotencyKey();
    return CreateNotificationOutboxCommand.of(
        "order",
        "Order",
        order.getId(),
        SELLER_CANCELLED_EVENT,
        "ORDER_CANCELLATION",
        audienceType,
        NotificationAudienceType.USER,
        NotificationChannel.IN_APP,
        NotificationSeverity.HIGH,
        targetKey,
        request.getSellerSub(),
        targetKey,
        SELLER_CANCELLED_EVENT,
        "판매자 사유로 주문이 취소되었습니다.",
        "판매자 재고 부족으로 주문 취소 및 환불 절차가 진행됩니다. 사유: " + request.getReason(),
        idempotencyKey,
        metadataJson,
        payloadJson,
        idempotencyKey);
  }

  private CancelOrderResponse toResponse(Order order) {
    return CancelOrderResponse.of(
        order.getId(),
        order.getOrderType().getCode(),
        order.getTargetId(),
        order.getQuantity(),
        order.getItemOwnerSub(),
        order.getOrderedSub(),
        order.getIdempotencyKey(),
        order.getStatus().getCode());
  }

  private static String escape(String value) {
    return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
  }
}

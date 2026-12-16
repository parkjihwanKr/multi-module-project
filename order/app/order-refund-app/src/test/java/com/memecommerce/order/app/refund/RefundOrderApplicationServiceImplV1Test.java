package com.memecommerce.order.app.refund;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.memecommerce.order.app.refund.policy.RefundOrderPolicyImplV1;
import com.memecommerce.order.contract.usecase.request.RefundOrderRequest;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.query.service.OrderQueryServiceV1;
import com.memecommerce.order.port.refund.service.RefundOrderServiceV1;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RefundOrderApplicationServiceImplV1Test {

  @Test
  void createsRefundingOrderForPromotionRegistrationWithoutSynchronouslyCancellingPromotion() {
    Order paidPromotionOrder = order("promotion-order-1", "promotion-1");

    RefundOrderApplicationServiceImplV1 service =
        new RefundOrderApplicationServiceImplV1(
            new RefundOrderPolicyImplV1(),
            proxy(OrderQueryServiceV1.class, (method, args) -> paidPromotionOrder),
            proxy(
                RefundOrderServiceV1.class,
                (method, args) ->
                    paidPromotionOrder.toBuilder()
                        .status(OrderStatus.REFUNDING)
                        .idempotencyKey("REFUND#promotion-order-1")
                        .build()));

    service.refund(
        RefundOrderRequest.of(
            "user-1",
            "promotion-order-1",
            "PROMOTION_REGISTRATION",
            "promotion-1",
            "refund-key-1",
            "payment-key-1",
            "CUSTOMER_REQUEST"));
  }

  @Test
  void returnsExistingRefundingOrderBeforeApplyingRefundableStatusPolicy() {
    Order refundingOrder =
        order("promotion-order-1", "promotion-1").toBuilder()
            .status(OrderStatus.REFUNDING)
            .idempotencyKey("REFUNDING#refund-key-1")
            .build();

    RefundOrderApplicationServiceImplV1 service =
        new RefundOrderApplicationServiceImplV1(
            new RefundOrderPolicyImplV1(),
            proxy(OrderQueryServiceV1.class, (method, args) -> refundingOrder),
            proxy(
                RefundOrderServiceV1.class,
                (method, args) -> {
                  throw new AssertionError("환불 재시도에서 상태 전이를 다시 실행하면 안 됩니다.");
                }));

    var response =
        service.refund(
            RefundOrderRequest.of(
                "user-1",
                "promotion-order-1",
                "PROMOTION_REGISTRATION",
                "promotion-1",
                "refund-key-1",
                "payment-key-1",
                "CUSTOMER_REQUEST"));

    assertEquals("REFUNDING", response.getStatus());
  }

  @Test
  void deliveredProductEntersReviewBeforePaymentRefund() {
    Order order = order("order-1", "product-1").toBuilder().orderType(OrderType.PRODUCT)
        .status(OrderStatus.COMPLETED).build();
    var service = productService(order, (method, args) -> {
      assertEquals("requestReturnReview", method.getName());
      return null;
    });

    var response = service.refund(RefundOrderRequest.of("user-1", "order-1", "PRODUCT", "product-1",
        "refund-key-1", "payment-key-1", "CHANGE_MIND"));

    assertTrue(response.isReviewPending());
    assertEquals("COMPLETED", response.getStatus());
  }

  @Test
  void approvedVerifiedReturnCostReducesTheRefundButDefectsCannotBeCharged() {
    Order order = order("order-1", "product-1").toBuilder().orderType(OrderType.PRODUCT)
        .status(OrderStatus.SHIPPING).build();
    var reviewed = productService(order, (method, args) -> {
      if ("getReturnReview".equals(method.getName()))
        return new RefundOrderServiceV1.ReturnRefundReview("CHANGE_MIND", "REFUNDING#refund-key-1");
      var command = (com.memecommerce.order.port.refund.usecase.command.RefundSyncOrderCommand) args[0];
      assertEquals(7_000L, command.getRefundAmount());
      assertEquals(3_000L, command.getReturnShippingCost());
      return order.toBuilder().status(OrderStatus.REFUNDING).build();
    });
    assertEquals("REFUNDING", reviewed.approveReturnRefund("order-1", 3_000L, "carrier receipt").getStatus());

    var defect = productService(order, (method, args) -> {
      assertEquals("getReturnReview", method.getName());
      return new RefundOrderServiceV1.ReturnRefundReview("PRODUCT_ISSUE", "REFUNDING#refund-key-1");
    });
    assertThrows(com.memecommerce.order.domain.exception.OrderCustomException.class,
        () -> defect.approveReturnRefund("order-1", 3_000L, "carrier receipt"));
  }

  private static RefundOrderApplicationServiceImplV1 productService(Order order, Invocation invocation) {
    return new RefundOrderApplicationServiceImplV1(new RefundOrderPolicyImplV1(),
        proxy(OrderQueryServiceV1.class, (method, args) -> order),
        proxy(RefundOrderServiceV1.class, invocation));
  }

  private static Order order(String id, String promotionId) {
    Instant now = Instant.parse("2026-09-21T00:00:00Z");
    return Order.builder()
        .id(id)
        .orderType(OrderType.PROMOTION_REGISTRATION)
        .targetId(promotionId)
        .quantity(1L)
        .price(BigDecimal.valueOf(10_000L))
        .totalPrice(BigDecimal.valueOf(10_000L))
        .status(OrderStatus.PAID)
        .orderedSub("user-1")
        .idempotencyKey("payment-key-1")
        .createdAt(now)
        .updatedAt(now)
        .ver(1L)
        .build();
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, Invocation invocation) {
    return (T)
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (ignored, method, args) -> invocation.invoke(method, args));
  }

  @FunctionalInterface
  private interface Invocation {
    Object invoke(java.lang.reflect.Method method, Object[] args);
  }
}

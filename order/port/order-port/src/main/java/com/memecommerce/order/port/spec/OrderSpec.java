package com.memecommerce.order.port.spec;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import java.math.BigDecimal;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

public final class OrderSpec {
  private OrderSpec() {}

  /**
   * (기존 OrderCreateSpec 대체)
   * - 결제 성공 콜백 이후 PREPARE -> PAID 확정용으로 쓸 거면
   *   id/orderId + idempotencyKey + paymentKey/amount/approvedAt 같은 필드로 재정리하는 걸 추천.
   * - 지금은 기존 필드 유지한 형태로 port로 내림.
   */
  @Getter
  public static final class Create {
    private final String id;                 // orderId
    private final String productId;
    private final BigDecimal price;          // 상품 하나 가격
    private final Long quantity;
    private final BigDecimal totalPrice;
    private final String productStatus;      // "ON_SALE" 등
    private final String idempotencyKey;
    private final String orderedNickname;

    // 결제 연동 값
    private final String paymentKey;
    private final String paymentProvider;
    private final String paymentMethod;

    @Builder(toBuilder = true)
    private Create(
        String id, String productId, BigDecimal price, Long quantity,
        BigDecimal totalPrice, String productStatus, String idempotencyKey,
        String orderedNickname, String paymentKey, String paymentProvider,
        String paymentMethod) {

      this.id = id;
      this.productId = DomainAssert.requireNonBlank("productId", productId);
      this.price = DomainAssert.requireNonNull("price", price);
      this.quantity = DomainAssert.requireNonNull("quantity", quantity);
      this.productStatus = DomainAssert.requireNonBlank("productStatus", productStatus);
      this.idempotencyKey = DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
      this.orderedNickname = DomainAssert.requireNonBlank("orderedNickname", orderedNickname);

      if (this.quantity <= 0)
        throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);
      if (!"ON_SALE".equals(this.productStatus))
        throw new OrderCustomException(OrderExceptionCode.ORDER_IS_NOT_ON_SALE);

      BigDecimal expected = this.price.multiply(BigDecimal.valueOf(this.quantity));
      if (totalPrice == null || expected.compareTo(totalPrice) != 0)
        throw new OrderCustomException(
            OrderExceptionCode.NOT_EQUAL_TO_MULTIPLY_QUANTITY_AND_PRICE);

      this.totalPrice = totalPrice;
      this.paymentKey = DomainAssert.requireNonBlank("paymentKey", paymentKey);
      this.paymentMethod = DomainAssert.requireNonBlank("paymentMethod", paymentMethod);
      this.paymentProvider = DomainAssert.requireNonBlank("paymentProvider", paymentProvider);
    }
  }

  /**
   * (기존 OrderCancelSpec 대체)
   */
  @Getter
  public static final class Cancel {
    private final String id;                 // orderId
    private final String productId;
    private final BigDecimal price;
    private final Long quantity;
    private final BigDecimal totalPrice;
    private final String productStatus;
    private final String idempotencyKey;
    private final String orderedNickname;
    private final String reason;

    @Builder(toBuilder = true)
    private Cancel(
        String id, String productId, BigDecimal price, Long quantity,
        BigDecimal totalPrice, String productStatus, String idempotencyKey,
        String orderedNickname, String reason) {

      this.id = DomainAssert.requireNonBlank("id", id);
      this.productId = DomainAssert.requireNonBlank("productId", productId);
      this.price = DomainAssert.requireNonNull("price", price);
      this.quantity = DomainAssert.requireNonNull("quantity", quantity);
      this.productStatus = DomainAssert.requireNonBlank("productStatus", productStatus);
      this.idempotencyKey = DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
      this.orderedNickname = DomainAssert.requireNonBlank("orderedNickname", orderedNickname);
      this.reason = DomainAssert.requireNonBlank("reason", reason);

      if (this.quantity <= 0)
        throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);
      if (!"ON_SALE".equals(this.productStatus))
        throw new OrderCustomException(OrderExceptionCode.ORDER_IS_NOT_ON_SALE);

      BigDecimal expected = this.price.multiply(BigDecimal.valueOf(this.quantity));
      if (totalPrice == null || expected.compareTo(totalPrice) != 0) {
        throw new OrderCustomException(OrderExceptionCode.NOT_EQUAL_TO_MULTIPLY_QUANTITY_AND_PRICE);
      }
      this.totalPrice = totalPrice;
    }
  }

  /**
   * (기존 OrderPaymentSpec 대체) - 결제 검증/요청용 최소 스펙
   */
  @Getter
  public static final class Payment {
    private final String orderId;
    private final String productId;
    private final BigDecimal totalPrice;

    @Builder(toBuilder = true)
    private Payment(String orderId, String productId, BigDecimal totalPrice) {
      this.productId = DomainAssert.requireNonBlank("productId", productId);
      this.orderId = DomainAssert.requireNonBlank("orderId", orderId);
      this.totalPrice = DomainAssert.requireNonNull("totalPrice", totalPrice);
    }
  }
}

package com.memecommerce.order.domain.spec;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

public final class OrderSpec {
  private OrderSpec() {}

  @Getter
  public static final class Prepare {
    private final String productId;
    private final BigDecimal price;          // 상품 하나 가격
    private final Long quantity;
    private final BigDecimal totalPrice;
    private final String productStatus;      // "ON_SALE" 등
    private final String orderedSub;
    private final String productOwnerSub;
    private final Boolean overwriteExisting;
    private final Boolean useProfileShippingInfo;
    private final String recipientName;
    private final String recipientPhoneNumber;
    private final String recipientAddress;
    private final String shippingMemo;

    @Builder(toBuilder = true)
    private Prepare(
        String productId, BigDecimal price, Long quantity,
        BigDecimal totalPrice, String productStatus, String orderedSub,
        Boolean overwriteExisting, String productOwnerSub, Boolean useProfileShippingInfo,
        String recipientName, String recipientPhoneNumber,
        String recipientAddress, String shippingMemo) {

      this.productId = DomainAssert.requireNonBlank("productId", productId);
      this.price = DomainAssert.requireNonNull("price", price);
      this.quantity = DomainAssert.requireNonNull("quantity", quantity);
      this.productStatus = DomainAssert.requireNonBlank("productStatus", productStatus);
      this.orderedSub = DomainAssert.requireNonBlank("orderedSub", orderedSub);
      this.productOwnerSub = DomainAssert.requireNonBlank("productOwnerSub", productOwnerSub);
      if(overwriteExisting == null){
        throw new IllegalArgumentException("overwriteExisting 필드를 추가해서 처리해주세요.");
      }else {
        this.overwriteExisting = overwriteExisting;
      }

      this.useProfileShippingInfo =
          DomainAssert.requireNonNull("useProfileShippingInfo", useProfileShippingInfo);
      if (Boolean.FALSE.equals(this.useProfileShippingInfo)) {
        this.recipientName =
            DomainAssert.requireNonBlank("recipientName", recipientName);
        this.recipientPhoneNumber =
            DomainAssert.requireNonBlank("recipientPhoneNumber", recipientPhoneNumber);
        this.recipientAddress =
            DomainAssert.requireNonBlank("recipientAddress", recipientAddress);
      } else {
        this.recipientName = recipientName;
        this.recipientPhoneNumber = recipientPhoneNumber;
        this.recipientAddress = recipientAddress;
      }

      if (this.quantity <= 0)
        throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);
      if (!"ON_SALE".equals(this.productStatus))
        throw new OrderCustomException(OrderExceptionCode.ORDER_IS_NOT_ON_SALE);

      BigDecimal expected = this.price.multiply(BigDecimal.valueOf(this.quantity));
      if (totalPrice == null || expected.compareTo(totalPrice) != 0)
        throw new OrderCustomException(
            OrderExceptionCode.NOT_EQUAL_TO_MULTIPLY_QUANTITY_AND_PRICE);

      this.totalPrice = calcTotalPrice(this.price, this.quantity);
      this.shippingMemo = shippingMemo;
    }
  }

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
    private final String orderedSub;

    // 결제 연동 값
    private final String paymentKey;
    private final String paymentProvider;
    private final String paymentMethod;

    @Builder(toBuilder = true)
    private Create(
        String id, String productId, BigDecimal price, Long quantity,
        BigDecimal totalPrice, String productStatus, String idempotencyKey,
        String orderedSub, String paymentKey, String paymentProvider,
        String paymentMethod) {

      this.id = id;
      this.productId = DomainAssert.requireNonBlank("productId", productId);
      this.price = DomainAssert.requireNonNull("price", price);
      this.quantity = DomainAssert.requireNonNull("quantity", quantity);
      this.productStatus = DomainAssert.requireNonBlank("productStatus", productStatus);
      this.idempotencyKey = DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
      this.orderedSub = DomainAssert.requireNonBlank("orderedSub", orderedSub);

      if (this.quantity <= 0)
        throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);
      if (!"ON_SALE".equals(this.productStatus))
        throw new OrderCustomException(OrderExceptionCode.ORDER_IS_NOT_ON_SALE);

      BigDecimal expected = this.price.multiply(BigDecimal.valueOf(this.quantity));
      if (totalPrice == null || expected.compareTo(totalPrice) != 0)
        throw new OrderCustomException(
            OrderExceptionCode.NOT_EQUAL_TO_MULTIPLY_QUANTITY_AND_PRICE);

      this.totalPrice = calcTotalPrice(this.price, this.quantity);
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
    private final String orderedSub;
    private final String reason;

    @Builder(toBuilder = true)
    private Cancel(
        String id, String productId, BigDecimal price, Long quantity,
        BigDecimal totalPrice, String productStatus, String idempotencyKey,
        String orderedSub, String reason) {

      this.id = DomainAssert.requireNonBlank("id", id);
      this.productId = DomainAssert.requireNonBlank("productId", productId);
      this.price = DomainAssert.requireNonNull("price", price);
      this.quantity = DomainAssert.requireNonNull("quantity", quantity);
      this.productStatus = DomainAssert.requireNonBlank("productStatus", productStatus);
      this.idempotencyKey = DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
      this.orderedSub = DomainAssert.requireNonBlank("orderedSub", orderedSub);
      this.reason = DomainAssert.requireNonBlank("reason", reason);

      if (this.quantity <= 0)
        throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);
      if (!"ON_SALE".equals(this.productStatus))
        throw new OrderCustomException(OrderExceptionCode.ORDER_IS_NOT_ON_SALE);

      BigDecimal expected = this.price.multiply(BigDecimal.valueOf(this.quantity));
      if (totalPrice == null || expected.compareTo(totalPrice) != 0) {
        throw new OrderCustomException(OrderExceptionCode.NOT_EQUAL_TO_MULTIPLY_QUANTITY_AND_PRICE);
      }
      this.totalPrice = calcTotalPrice(this.price, this.quantity);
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

  private static BigDecimal calcTotalPrice(
      BigDecimal productPrice, Long orderedProductQuantity){
    return productPrice.multiply(BigDecimal.valueOf(orderedProductQuantity));
  }
}

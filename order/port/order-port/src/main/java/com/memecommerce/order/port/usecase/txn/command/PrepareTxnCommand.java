package com.memecommerce.order.port.usecase.txn.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import java.time.Duration;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PrepareTxnCommand {

  public enum PrepareMode { NEW, REUSE, OVERWRITE }

  private final PrepareMode mode;

  // NEW / OVERWRITE에서 사용
  private final String orderId;
  private final String idempotencyKey;

  // 공통
  private final String productId;
  private final long quantity;
  private final String orderedSub;
  private final Duration holdTtl;

  // 수령인 정보
  private final Boolean useProfileShippingInfo;
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;

  // 중복 케이스
  private final String prevOrderId; // REUSE/OVERWRITE 필수
  private final long prevQuantity;  // OVERWRITE 필수

  private final String expectedPrevIdempotencyKey;
  private final String productOwnerSub;
  private final String productOwnerNickname;

  @Builder
  private PrepareTxnCommand(
      PrepareMode mode, String orderId, String idempotencyKey, String productId,
      long quantity, String orderedSub, Duration holdTtl,
      Boolean useProfileShippingInfo, String recipientName,
      String recipientPhoneNumber, String recipientAddress, String shippingMemo,
      String prevOrderId, long prevQuantity, String expectedPrevIdempotencyKey,
      String productOwnerSub, String productOwnerNickname) {
    DomainAssert.requireNonNull("mode", mode);
    DomainAssert.requireNonBlank("productId", productId);
    OrderAssert.requirePositiveQuantity(quantity);
    DomainAssert.requireNonBlank("orderedSub", orderedSub);

    // REUSE는 "쓰기 없음"이므로 TTL/수령인 검증을 강제하지 않음
    if (mode != PrepareMode.REUSE) {
      DomainAssert.requireNonNull("holdTtl", holdTtl);
      DomainAssert.requireNonBlank("productOwnerSub", productOwnerSub);
      DomainAssert.requireNonBlank("productOwnerNickname", productOwnerNickname);

      // 프로필 배송정보를 쓰지 않으면, 수령인 필드는 필수로 받는 게 안전
      // (정책으로 빼도 되지만, txn 커맨드에서도 최소한의 불변조건 보장)
      if (!Boolean.TRUE.equals(useProfileShippingInfo)) {
        DomainAssert.requireNonBlank("recipientName", recipientName);
        DomainAssert.requireNonBlank("recipientPhoneNumber", recipientPhoneNumber);
        DomainAssert.requireNonBlank("recipientAddress", recipientAddress);
      }
    }

    switch (mode) {
      case NEW -> {
        DomainAssert.requireNonBlank("orderId", orderId);
        OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
      }
      case REUSE -> {
        DomainAssert.requireNonBlank("prevOrderId", prevOrderId);
        OrderAssert.requireIdempotencyKey(
            "expectedPrevIdempotencyKey", expectedPrevIdempotencyKey);
      }
      case OVERWRITE -> {
        DomainAssert.requireNonBlank("orderId", orderId);
        OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
        DomainAssert.requireNonBlank("prevOrderId", prevOrderId);
        OrderAssert.requirePositiveQuantity(prevQuantity);
      }
    }

    this.mode = mode;
    this.orderId = orderId;
    this.idempotencyKey =
        idempotencyKey == null
            ? null
            : OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.productId = productId;
    this.quantity = OrderAssert.requirePositiveQuantity(quantity);
    this.orderedSub = orderedSub;
    this.holdTtl = holdTtl;

    this.useProfileShippingInfo = useProfileShippingInfo;
    this.recipientName = recipientName;
    this.recipientPhoneNumber = recipientPhoneNumber;
    this.recipientAddress = recipientAddress;
    this.shippingMemo = shippingMemo;

    this.prevOrderId = prevOrderId;
    this.prevQuantity = prevQuantity;
    this.expectedPrevIdempotencyKey =
        expectedPrevIdempotencyKey == null
            ? null
            : OrderAssert.requireIdempotencyKey(
                "expectedPrevIdempotencyKey", expectedPrevIdempotencyKey);
    this.productOwnerNickname = productOwnerNickname;
    this.productOwnerSub = productOwnerSub;
  }
}

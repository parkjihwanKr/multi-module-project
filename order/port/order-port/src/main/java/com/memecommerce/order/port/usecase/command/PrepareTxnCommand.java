package com.memecommerce.order.port.usecase.command;

import com.memecommerce.common.domain.DomainAssert;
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

  // 중복 케이스
  private final String prevOrderId; // REUSE/OVERWRITE 필수
  private final long prevQuantity;  // OVERWRITE 필수

  private final String expectedPrevIdempotencyKey;

  @Builder
  public PrepareTxnCommand(
      PrepareMode mode, String orderId, String idempotencyKey, String productId,
      long quantity, String orderedSub, Duration holdTtl, String prevOrderId,
      long prevQuantity, String expectedPrevIdempotencyKey) {
    DomainAssert.requireNonNull("mode", mode);
    DomainAssert.requireNonBlank("productId", productId);
    if (quantity <= 0L) throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);
    DomainAssert.requireNonBlank("orderedSub", orderedSub);

    if (mode != PrepareMode.REUSE)
      DomainAssert.requireNonNull("holdTtl", holdTtl);

    switch (mode) {
      case NEW -> {
        DomainAssert.requireNonBlank("orderId", orderId);
        DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
      }
      case REUSE -> {
        DomainAssert.requireNonBlank("prevOrderId", prevOrderId);
        DomainAssert.requireNonBlank("expectedPrevIdempotencyKey", expectedPrevIdempotencyKey);
      }
      case OVERWRITE -> {
        DomainAssert.requireNonBlank("orderId", orderId);
        DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
        DomainAssert.requireNonBlank("prevOrderId", prevOrderId);
        if (prevQuantity <= 0L)
          throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);
      }
    }

    this.mode = mode;
    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.productId = productId;
    this.quantity = quantity;
    this.orderedSub = orderedSub;
    this.holdTtl = holdTtl;
    this.prevOrderId = prevOrderId;
    this.prevQuantity = prevQuantity;
    this.expectedPrevIdempotencyKey = expectedPrevIdempotencyKey;
  }
}

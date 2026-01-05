package com.memecommerce.order.port.usecase;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import java.time.Duration;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PrepareTxnCommand {

  private final String orderId;
  private final String idempotencyKey;

  private final String productId;
  private final long quantity;
  private final String orderedSub;

  private final Duration holdTtl;
  private final boolean overwriteExisting;

  @Builder
  public PrepareTxnCommand(
      String orderId, String idempotencyKey, String productId,
      long quantity, String orderedSub, Duration holdTtl, boolean overwriteExisting) {
    DomainAssert.requireNonBlank("orderId", orderId);
    DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    DomainAssert.requireNonBlank("productId", productId);
    if(quantity <= 0L)
      throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);
    DomainAssert.requireNonBlank("orderedSub", orderedSub);
    DomainAssert.requireNonNull("holdTtl", holdTtl);

    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.productId = productId;
    this.quantity = quantity;
    this.orderedSub = orderedSub;
    this.holdTtl = holdTtl;
    this.overwriteExisting = overwriteExisting;
  }

  /**
   * app 커맨드 + 상품 스냅샷을 받아 Txn 커맨드로 변환.
   * - 여기서 orderId/idemKey를 생성(= Prepare 단계에서 확정)해도 되고,
   * - 이미 cmd에 있으면 그걸 사용해도 됨.
   *
   * productSnapshot은 여기에서 가격 검증/총액 계산에 쓰고 싶으면 확장.
   */
//  public static PrepareTxnCommand from(PrepareOrderCommand cmd, Object productSnapshot /*ProductSnapshot*/ ) {
//    DomainAssert.requireNonNull("cmd", cmd);
//    // DomainAssert.requireNonNull("productSnapshot", productSnapshot);
//
//    return PrepareTxnCommand.builder()
//        .orderId(UUID.randomUUID().toString())
//        .idempotencyKey(UUID.randomUUID().toString())
//        .productId(cmd.getProductId())
//        .quantity(cmd.getQuantity())
//        .orderedSub(cmd.getOrderedSub())
//        .holdTtl(cmd.getHoldTtl())
//        .build();
//  }
}

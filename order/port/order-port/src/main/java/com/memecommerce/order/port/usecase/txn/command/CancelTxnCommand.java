package com.memecommerce.order.port.usecase.txn.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CancelTxnCommand {

  private final String id;
  private final String idempotencyKey;
  private final Long expectedVer;
  private final String productId;
  private final Long quantity;
  private final String orderedSub;
  private final String reason;
  private final String reasonCode;

  @Builder
  private CancelTxnCommand(
      String id, String idempotencyKey, Long expectedVer, String productId,
      Long quantity, String orderedSub, String reason, String reasonCode){
    ValidationAssert.requireNonBlank("id", id);
    OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("productId", productId);
    OrderAssert.requirePositiveQuantity("quantity", quantity);

    ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    ValidationAssert.requireNonBlank("reason", reason);
    ValidationAssert.requireNonBlank("reasonCode", reasonCode);

    OrderTerminationReason cr = OrderTerminationReason.fromCode(reasonCode);
    if (!OrderTerminationReason.exist(cr))
      throw new OrderCustomException(OrderExceptionCode.NOT_EXIST_REASON_CODE);

    this.id = id;
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.expectedVer = expectedVer;
    this.productId = productId;
    this.quantity = OrderAssert.requirePositiveQuantity("quantity", quantity);
    this.orderedSub = orderedSub;
    this.reason = reason;
    this.reasonCode = reasonCode;
  }

  public static CancelTxnCommand of(
      String id, String idempotencyKey, String productId,
      Long quantity, String orderedSub, String reason, String reasonCode){
    return of(id, idempotencyKey, null, productId, quantity, orderedSub, reason, reasonCode);
  }

  public static CancelTxnCommand of(
      String id, String idempotencyKey, Long expectedVer, String productId,
      Long quantity, String orderedSub, String reason, String reasonCode){
    return CancelTxnCommand.builder()
        .id(id)
        .idempotencyKey(idempotencyKey)
        .expectedVer(expectedVer)
        .productId(productId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .reason(reason)
        .reasonCode(reasonCode)
        .build();
  }
}

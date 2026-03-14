package com.memecommerce.order.port.usecase.txn.command;

import com.memecommerce.common.domain.DomainAssert;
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
  private final String productId;
  private final Long quantity;
  private final String orderedSub;
  private final String reason;
  private final String reasonCode;

  @Builder
  private CancelTxnCommand(
      String id, String idempotencyKey, String productId,
      Long quantity, String orderedSub, String reason, String reasonCode){
    // 1) 검증
    DomainAssert.requireNonBlank("id", id);
    DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    DomainAssert.requireNonBlank("productId", productId);
    DomainAssert.requireNonNull("quantity", quantity);

    if (quantity <= 0)
      throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);

    DomainAssert.requireNonBlank("orderedSub", orderedSub);
    DomainAssert.requireNonBlank("reason", reason);
    DomainAssert.requireNonBlank("reasonCode", reasonCode);

    // 2) 서버에 부합하는 삭제 사유 코드가 있는지? -> Client에서 이상한 코드 공격 방지
    OrderTerminationReason cr = OrderTerminationReason.fromCode(reasonCode);
    if (!OrderTerminationReason.exist(cr))
      throw new OrderCustomException(OrderExceptionCode.NOT_EXIST_REASON_CODE);

    this.id = id;
    this.idempotencyKey = idempotencyKey;
    this.productId = productId;
    this.quantity = quantity;
    this.orderedSub = orderedSub;
    this.reason = reason;
    this.reasonCode = reasonCode;
  }

  public static CancelTxnCommand of(
      String id, String idempotencyKey, String productId,
      Long quantity, String orderedSub, String reason, String reasonCode){
    return CancelTxnCommand.builder()
        .id(id)
        .idempotencyKey(idempotencyKey)
        .productId(productId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .reason(reason)
        .reasonCode(reasonCode)
        .build();
  }
}

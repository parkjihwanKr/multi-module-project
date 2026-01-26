package com.memecommerce.order.port.usecase.general.result;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.txn.result.PrepareTxnResult;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOrderResult {
  private final String orderId;
  private final String idempotencyKey;
  private final String reservedAt;
  private final boolean duplicated;

  public static PrepareOrderResult from(
      Order order, Long reservedAt, boolean isDuplicated){
    return PrepareOrderResult.builder()
        .orderId(order.getId())
        .idempotencyKey(order.getIdempotencyKey())
        .reservedAt(reservedAt.toString())
        .duplicated(isDuplicated)
        .build();
  }
}

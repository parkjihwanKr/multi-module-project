package com.memecommerce.order.app.plan;

import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
/** 취소 처리에 필요한 트랜잭션 명세를 감싼다. */
public class CancelOrderPlan {
  private final CancelTxnCommand txnCommand;

  public static CancelOrderPlan from(CancelTxnCommand txnCommand) {
    return CancelOrderPlan.builder()
        .txnCommand(txnCommand)
        .build();
  }
}

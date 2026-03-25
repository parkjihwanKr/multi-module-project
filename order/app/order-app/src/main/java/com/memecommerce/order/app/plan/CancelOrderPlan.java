package com.memecommerce.order.app.plan;

import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CancelOrderPlan {
  private final CancelTxnCommand txnCommand;

  public static CancelOrderPlan from(CancelTxnCommand txnCommand) {
    return CancelOrderPlan.builder()
        .txnCommand(txnCommand)
        .build();
  }
}

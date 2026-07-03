package com.memecommerce.order.app.cancel.plan;

import com.memecommerce.order.port.cancel.usecase.command.CancelTxnCommand;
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

package com.memecommerce.order.app.plan;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchOrderPlan {

  private final PatchTxnCommand txnCommand;

  public static PatchOrderPlan from(PatchTxnCommand txnCommand) {
    ValidationAssert.requireNonNull("txnCommand", txnCommand);
    return PatchOrderPlan.builder()
        .txnCommand(txnCommand)
        .build();
  }
}

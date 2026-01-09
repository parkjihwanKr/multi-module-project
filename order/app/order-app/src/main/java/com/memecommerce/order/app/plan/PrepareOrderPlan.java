package com.memecommerce.order.app.plan;

import com.memecommerce.order.port.usecase.command.PrepareTxnCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOrderPlan {
  private final PrepareTxnCommand txnCommand;
  private final boolean isDuplicated;

  public static PrepareOrderPlan from(PrepareTxnCommand txnCommand, boolean isDuplicated){
    return PrepareOrderPlan.builder()
        .txnCommand(txnCommand)
        .isDuplicated(isDuplicated)
        .build();
  }
}

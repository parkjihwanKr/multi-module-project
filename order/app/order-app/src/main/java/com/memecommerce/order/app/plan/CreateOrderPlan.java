package com.memecommerce.order.app.plan;

import com.memecommerce.order.port.usecase.txn.command.CreateTxnCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
/** 二쇰Ц ?앹꽦???꾩슂???몃옖??뀡 紐낆꽭瑜?媛먯떬?? */
public class CreateOrderPlan {

  private final CreateTxnCommand txnCommand;
  private final boolean duplicated;

  public static CreateOrderPlan from(CreateTxnCommand txnCommand, boolean duplicated) {
    return CreateOrderPlan.builder()
        .txnCommand(txnCommand)
        .duplicated(duplicated)
        .build();
  }
}

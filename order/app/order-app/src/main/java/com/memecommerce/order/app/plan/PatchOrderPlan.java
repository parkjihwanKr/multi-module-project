package com.memecommerce.order.app.plan;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
/** 二쇰Ц ?섏젙 泥섎━???꾩슂???몃옖??뀡 紐낆꽭瑜?媛먯떬?? */
public class PatchOrderPlan {

  private final PatchTxnCommand txnCommand;

  public static PatchOrderPlan from(PatchTxnCommand txnCommand) {
    DomainAssert.requireNonNull("txnCommand", txnCommand);
    return PatchOrderPlan.builder()
        .txnCommand(txnCommand)
        .build();
  }
}

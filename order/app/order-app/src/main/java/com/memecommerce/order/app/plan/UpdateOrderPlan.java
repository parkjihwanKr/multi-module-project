package com.memecommerce.order.app.plan;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.port.usecase.txn.command.UpdateTxnCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
/** 주문 수정 처리에 필요한 트랜잭션 명세를 감싼다. */
public class UpdateOrderPlan {

  private final UpdateTxnCommand txnCommand;

  public static UpdateOrderPlan from(UpdateTxnCommand txnCommand) {
    DomainAssert.requireNonNull("txnCommand", txnCommand);
    return UpdateOrderPlan.builder()
        .txnCommand(txnCommand)
        .build();
  }
}

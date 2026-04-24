package com.memecommerce.order.app.plan;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
/** 주문 수정 처리에 필요한 트랜잭션 명세를 감싼다. */
public class PatchOrderPlan {

  private final PatchTxnCommand txnCommand;

  public static PatchOrderPlan from(PatchTxnCommand txnCommand) {
    DomainAssert.requireNonNull("txnCommand", txnCommand);
    return PatchOrderPlan.builder()
        .txnCommand(txnCommand)
        .build();
  }
}

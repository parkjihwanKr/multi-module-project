package com.memecommerce.order.app.plan;

import com.memecommerce.order.port.usecase.txn.command.CreateTxnCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
/** 주문 생성에 필요한 트랜잭션 명세를 감싼다. */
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

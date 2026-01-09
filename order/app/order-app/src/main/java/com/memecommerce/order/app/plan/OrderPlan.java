package com.memecommerce.order.app.plan;

import com.memecommerce.order.port.usecase.command.PrepareTxnCommand;
import lombok.Builder;
import lombok.Getter;

public final class OrderPlan {

  private OrderPlan() {}

  @Getter
  @Builder
  public static class Prepare {
    private final PrepareTxnCommand txnCommand;
    private final boolean duplicated;

    public static Prepare from(PrepareTxnCommand txnCommand, boolean duplicated) {
      return Prepare.builder()
          .txnCommand(txnCommand)
          .duplicated(duplicated)
          .build();
    }
  }

  @Getter
  @Builder
  public static class Create {
    // 예: CreateTxnCommand txnCommand;
    // 예: boolean reused; (이미 CONFIRM이면 멱등 성공)
  }

  @Getter
  @Builder
  public static class Cancel {
    // 예: CancelTxnCommand txnCommand;
  }
}

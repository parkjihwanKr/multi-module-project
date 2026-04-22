package com.memecommerce.order.app.plan;

import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CheckoutOrderPlan {
  public enum StockAction {
    NONE,
    INCREASE_RESERVED,
    DECREASE_RESERVED
  }

  private final DraftPrepareCommand orderCommand;
  private final HoldInventoryReservationCommand reservationCommand;
  private final StockAction stockAction;
  private final long inventoryDelta;
  private final PrepareMode prepareMode;
  private final boolean duplicated;

  public static CheckoutOrderPlan of(
      DraftPrepareCommand orderCommand,
      HoldInventoryReservationCommand reservationCommand,
      StockAction stockAction,
      long inventoryDelta,
      PrepareMode prepareMode,
      boolean duplicated) {
    return CheckoutOrderPlan.builder()
        .orderCommand(orderCommand)
        .reservationCommand(reservationCommand)
        .stockAction(stockAction)
        .inventoryDelta(inventoryDelta)
        .prepareMode(prepareMode)
        .duplicated(duplicated)
        .build();
  }
}

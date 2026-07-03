package com.memecommerce.order.app.prepare.plan;

import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import com.memecommerce.order.app.prepare.command.HoldInventoryReservationCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOrderPlan {
  public enum PrepareMode { NEW, REUSE, OVERWRITE }

  public enum InventoryAction {
    NONE,
    INCREASE_RESERVED,
    DECREASE_RESERVED
  }

  private final DraftPrepareCommand orderCommand;
  private final HoldInventoryReservationCommand reservationCommand;
  private final InventoryAction inventoryAction;
  private final long inventoryDelta;
  private final PrepareMode prepareMode;
  private final boolean duplicated;

  public static PrepareOrderPlan of(
      DraftPrepareCommand orderCommand,
      HoldInventoryReservationCommand reservationCommand,
      InventoryAction inventoryAction,
      long inventoryDelta,
      PrepareMode prepareMode,
      boolean duplicated
  ) {
    return PrepareOrderPlan.builder()
        .orderCommand(orderCommand)
        .reservationCommand(reservationCommand)
        .inventoryAction(inventoryAction)
        .inventoryDelta(inventoryDelta)
        .prepareMode(prepareMode)
        .duplicated(duplicated)
        .build();
  }
}

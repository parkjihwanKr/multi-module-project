package com.memecommerce.order.app.plan;

import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
/** 二쇰Ц 以鍮??④퀎?먯꽌 ?꾩슂??紐낅졊怨?蹂댁“ ?뺣낫瑜??대뒗?? */
public class PrepareOrderPlan {

  /** 以鍮?泥섎━ ???ш퀬 ?덉빟 ?섎웾???대뼸寃?議곗젙?좎? ?섑??몃떎. */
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

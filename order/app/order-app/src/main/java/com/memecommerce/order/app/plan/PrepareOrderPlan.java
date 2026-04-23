package com.memecommerce.order.app.plan;

import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
/** 주문 준비 단계에서 필요한 명령과 보조 정보를 담는다. */
public class PrepareOrderPlan {

  /** 준비 처리 시 재고 예약 수량을 어떻게 조정할지 나타낸다. */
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

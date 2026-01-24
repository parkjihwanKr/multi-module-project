package com.memecommerce.order.app.plan;

import com.memecommerce.order.port.usecase.txn.command.OrderDraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import com.memecommerce.reservation.port.usecase.command.InventoryReservationHoldCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOrderPlan {

  public enum InventoryAction {
    NONE,         // REUSE: 재고 변경 없음
    APPLY_DELTA   // NEW/OVERWRITE: delta 적용
  }

  // 1) Order BC
  private final OrderDraftPrepareCommand orderCommand;

  // 2) InventoryReservation BC (REUSE면 null 가능)
  private final InventoryReservationHoldCommand reservationCommand;

  // 3) Inventory BC (write-only) - delta 기반
  private final InventoryAction inventoryAction;

  /**
   * delta > 0 : 더 예약해야 함 => available 감소
   * delta < 0 : 예약이 줄었음 => available 증가
   * delta == 0: 변화 없음
   */
  private final long inventoryDelta;

  // order/reservation 쪽 분기에 필요한 모드(Inventory에는 사용하지 않음)
  private final PrepareMode prepareMode;

  // 결과/플로우
  private final boolean duplicated;

  public static PrepareOrderPlan of(
      OrderDraftPrepareCommand orderCommand,
      InventoryReservationHoldCommand reservationCommand,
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

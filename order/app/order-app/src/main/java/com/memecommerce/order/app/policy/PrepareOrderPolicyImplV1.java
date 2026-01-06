package com.memecommerce.order.app.policy;

import com.memecommerce.order.app.plan.PrepareOrderPlan;
import com.memecommerce.order.app.usecase.command.PrepareOrderCommand;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.command.PrepareTxnCommand;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PrepareOrderPolicyImplV1 implements PrepareOrderPolicyV1{
  private static final Duration REUSE_MIN_REMAINING = Duration.ofSeconds(30);

  private final InventoryReservationServiceV1 inventoryReservationService;

  @Override
  public PrepareOrderPlan plan(
      PrepareOrderCommand cmd, ProductSnapshot snapshot, Optional<Order> existingOrderOpt) {
    // 정책 3-1) 기존 주문이 없으면: overwriteExisting 무시하고 신규 준비
    if (existingOrderOpt.isEmpty()) {
      PrepareTxnCommand txnCmd = PrepareOrderCommand.toPrepareTxnCommand(
          newId(), newKey(), cmd, snapshot.getId());
      return PrepareOrderPlan.from(txnCmd, false);
    }

    Order existing = existingOrderOpt.get();

    // 정책 3-2) 기존 주문이 있고, overwriteExisting=false면 재사용
    if (!cmd.isOverwriteExisting()) {
     inventoryReservationService.assertReusableTtl(
          existing.getId(), existing.getProductId(), REUSE_MIN_REMAINING);

      PrepareTxnCommand txnCmd
          = PrepareOrderCommand.toPrepareTxnCommandNotOverwrite(existing);

      return PrepareOrderPlan.from(txnCmd, true);
    }

    // 정책 3-3) 기존 주문이 있고, overwriteExisting=true면 신규 준비(덮어쓰기)
    PrepareTxnCommand txnCmd = PrepareOrderCommand.toPrepareTxnCommand(
        newId(), newKey(), cmd, snapshot.getId());

    return PrepareOrderPlan.from(txnCmd, true);
  }

  private static String newId() {
    return UUID.randomUUID().toString();
  }

  private static String newKey() {
    return UUID.randomUUID().toString();
  }
}

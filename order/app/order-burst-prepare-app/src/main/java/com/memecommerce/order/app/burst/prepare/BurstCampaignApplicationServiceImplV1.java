package com.memecommerce.order.app.burst.prepare;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import com.memecommerce.order.contract.app.BurstCampaignApplicationServiceV1;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.port.burst.prepare.BurstCampaignControlServiceV1;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

public final class BurstCampaignApplicationServiceImplV1 implements BurstCampaignApplicationServiceV1 {
  private final InventoryQueryOutboundPortV1 inventory;
  private final BurstCampaignControlServiceV1 control;
  private final String productId;
  private final List<String> inventoryIds;
  private final Instant start;
  private final Instant end;
  private final Clock clock;

  public BurstCampaignApplicationServiceImplV1(InventoryQueryOutboundPortV1 inventory,
      BurstCampaignControlServiceV1 control, String productId, List<String> inventoryIds,
      Instant start, Instant end, Clock clock) {
    this.inventory = ValidationAssert.requireNonNull("inventory", inventory);
    this.control = ValidationAssert.requireNonNull("control", control);
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    ValidationAssert.requireNonNull("inventoryIds", inventoryIds);
    if (inventoryIds.isEmpty() || inventoryIds.size() > 10)
      throw OrderCustomException.invalidArgument("행사 재고 ID는 1~10개가 필요합니다.");
    inventoryIds.forEach(id -> ValidationAssert.requireNonBlank("inventoryId", id));
    this.inventoryIds = List.copyOf(inventoryIds);
    this.start = ValidationAssert.requireNonNull("start", start);
    this.end = ValidationAssert.requireNonNull("end", end);
    if (!end.isAfter(start)) throw OrderCustomException.invalidArgument("행사 종료 시각은 시작 시각 이후여야 합니다.");
    this.clock = ValidationAssert.requireNonNull("clock", clock);
  }

  public void assertAccepting(String requestedProductId) {
    if (!productId.equals(requestedProductId))
      throw OrderCustomException.invalidArgument("현재 타임세일 대상 상품이 아닙니다.");
    Instant now = clock.instant();
    if (now.isBefore(start) || !now.isBefore(end) || control.isClosed())
      throw OrderCustomException.invalidArgument("타임세일 신규 주문 접수가 종료되었거나 아직 시작되지 않았습니다.");
  }

  public void monitor() {
    try {
      monitorCampaign();
    } catch (OrderCustomException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("행사 종료 상태 확인에 실패했습니다.", exception);
    }
  }

  private void monitorCampaign() {
    // 1) 종료된 행사는 복원 재고가 생겨도 다시 열지 않는다.
    if (control.isClosed()) {
      if (!control.isCapacityReduced()) control.reduceCapacity();
      return;
    }
    Instant now = clock.instant();
    if (now.isBefore(start)) return;
    // 2) 종료 시각 또는 모든 옵션의 주문 가능 재고 소진을 확인한다.
    if (!now.isBefore(end)) {
      control.close("SALE_ENDED");
    } else {
      var stock = inventory.getSummary(productId, inventoryIds);
      if (stock.getAvailableQty() == null || stock.getAvailableQty() < 0)
        throw OrderCustomException.operationFailed("행사 재고 수량을 확인할 수 없습니다.");
      if (stock.getAvailableQty() > 0) return;
      // 예약 중인 수량은 결제 실패/만료 시 다시 판매할 수 있다.
      if (stock.getReservedQty() == null || stock.getReservedQty() > 0
          || stock.getTotalQty() == null || stock.getTotalQty() > 0) return;
      control.close("SOLD_OUT");
    }
    // 3) 접수 API만 축소한다. 기존 큐·예약·Outbox·재시도는 계속 처리한다.
    control.reduceCapacity();
  }
}

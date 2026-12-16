package com.memecommerce.order.app.burst.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.memecommerce.inventory.port.export.service.InventoryQueryOutboundPortV1;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.inventory.port.export.snapshot.InventorySnapshot;
import com.memecommerce.order.port.burst.prepare.BurstCampaignControlServiceV1;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class BurstCampaignApplicationServiceTest {
  final InventoryQueryOutboundPortV1 stock = mock(InventoryQueryOutboundPortV1.class);
  final BurstCampaignControlServiceV1 control = mock(BurstCampaignControlServiceV1.class);
  final Instant end = Instant.parse("2026-10-15T08:15:00Z");
  final List<String> ids = List.of("variant-a", "variant-b");
  BurstCampaignApplicationServiceImplV1 service(Instant now) {
    return new BurstCampaignApplicationServiceImplV1(stock, control, "product", ids,
        end.minus(Duration.ofMinutes(45)), end, Clock.fixed(now, ZoneOffset.UTC));
  }
  @Test void soldOutClosesBeforeReducingCapacity() {
    when(stock.getSummary("product", ids)).thenReturn(InventorySnapshot.of("product", 0L, 0L, 0L));
    service(end.minusSeconds(600)).monitor();
    var ordered = inOrder(control); ordered.verify(control).isClosed();
    ordered.verify(control).close("SOLD_OUT"); ordered.verify(control).reduceCapacity();
  }
  @Test void fullyReservedStockDoesNotMeanPaymentsSucceeded() {
    when(stock.getSummary("product", ids)).thenReturn(InventorySnapshot.of("product", 0L, 1000L, 1000L));
    service(end.minusSeconds(600)).monitor();
    verify(control, never()).close(anyString());
    verify(control, never()).reduceCapacity();
  }
  @Test void remainingVariantStockDoesNotClose() {
    when(stock.getSummary("product", ids)).thenReturn(InventorySnapshot.of("product", 1L, 999L, 1000L));
    service(end.minusSeconds(600)).monitor();
    verify(control, never()).close(anyString()); verify(control, never()).reduceCapacity();
  }
  @Test void restoredStockCannotReopenClosedSaleAndFailedReductionRetries() {
    when(control.isClosed()).thenReturn(true);
    service(end.minusSeconds(600)).monitor();
    verifyNoInteractions(stock); verify(control).reduceCapacity();
    assertThrows(RuntimeException.class, () -> service(end.minusSeconds(600)).assertAccepting("product"));
  }
  @Test void completedReductionIsNotRepeated() {
    when(control.isClosed()).thenReturn(true); when(control.isCapacityReduced()).thenReturn(true);
    service(end).monitor(); verifyNoInteractions(stock); verify(control, never()).reduceCapacity();
  }
  @Test void exactSeoul171500EndsSaleWithoutReadingInventory() {
    service(end).monitor(); verifyNoInteractions(stock); verify(control).close("SALE_ENDED");
    assertThrows(RuntimeException.class, () -> service(end).assertAccepting("product"));
  }
  @Test void beforeSaleDoesNotCloseEvenIfStockIsNotCreatedYet() {
    service(end.minus(Duration.ofHours(3))).monitor(); verifyNoInteractions(stock);
    verify(control, never()).reduceCapacity();
  }
  @Test void missingInventoryDoesNotPretendToBeSoldOut() {
    when(stock.getSummary("product", ids)).thenThrow(new IllegalStateException("재고 조회 실패"));
    assertThrows(OrderCustomException.class, () -> service(end.minusSeconds(600)).monitor());
    verify(control, never()).close(anyString()); verify(control, never()).reduceCapacity();
  }
  @Test void wrongProductIsRejected() {
    assertThrows(RuntimeException.class, () -> service(end.minusSeconds(600)).assertAccepting("other"));
  }
}

package com.memecommerce.order.app.burst.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.memecommerce.order.contract.app.BurstCampaignApplicationServiceV1;
import com.memecommerce.order.contract.app.BurstPrepareProductOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CampaignAwareBurstPrepareApplicationServiceTest {
  final BurstPrepareProductOrderApplicationServiceV1 delegate = mock(BurstPrepareProductOrderApplicationServiceV1.class);
  final BurstCampaignApplicationServiceV1 campaign = mock(BurstCampaignApplicationServiceV1.class);
  final PrepareOrderLineRequest request = mock(PrepareOrderLineRequest.class);
  final CampaignAwareBurstPrepareApplicationService service = new CampaignAwareBurstPrepareApplicationService(delegate, campaign);
  void request() {
    when(request.getIdempotencyKey()).thenReturn("key"); when(request.getOrderedSub()).thenReturn("buyer");
    var item = mock(PrepareOrderLineRequest.Item.class); when(item.getTargetId()).thenReturn("product");
    when(request.getItems()).thenReturn(List.of(item));
  }
  @Test void closedSaleRejectsNewKeyBeforeEnqueue() {
    request(); when(delegate.getStatus("key", "buyer")).thenReturn(Optional.empty());
    doThrow(new IllegalStateException("종료된 행사")).when(campaign).assertAccepting("product");
    assertThrows(IllegalStateException.class, () -> service.enqueue(request));
    verify(delegate, never()).enqueue(any());
  }
  @Test void existingKeyStillUsesOriginalPayloadAndOwnershipValidation() {
    request(); when(delegate.getStatus("key", "buyer")).thenReturn(Optional.of(mock(QueuedProductOrderStatus.class)));
    when(delegate.enqueue(request)).thenThrow(new IllegalArgumentException("동일 키의 payload 불일치"));
    assertThrows(IllegalArgumentException.class, () -> service.enqueue(request));
    verifyNoInteractions(campaign); verify(delegate).enqueue(request);
  }
}

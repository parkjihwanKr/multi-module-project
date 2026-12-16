package com.memecommerce.order.app.burst.prepare;

import com.memecommerce.order.contract.app.BurstCampaignApplicationServiceV1;
import com.memecommerce.order.contract.app.BurstPrepareProductOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.contract.usecase.request.ConsumeProductOrderRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import java.util.Optional;

public final class CampaignAwareBurstPrepareApplicationService
    implements BurstPrepareProductOrderApplicationServiceV1 {
  private final BurstPrepareProductOrderApplicationServiceV1 delegate;
  private final BurstCampaignApplicationServiceV1 campaign;

  public CampaignAwareBurstPrepareApplicationService(
      BurstPrepareProductOrderApplicationServiceV1 delegate,
      BurstCampaignApplicationServiceV1 campaign) {
    this.delegate = delegate; this.campaign = campaign;
  }

  @Override
  public QueuedProductOrderStatus enqueue(PrepareOrderLineRequest request) {
    // 기존 키 재접수는 종료 이후에도 기존 멱등성·payload 검증 경로를 사용한다.
    if (delegate.getStatus(request.getIdempotencyKey(), request.getOrderedSub()).isEmpty())
      campaign.assertAccepting(request.getItems().get(0).getTargetId());
    return delegate.enqueue(request);
  }

  @Override
  public void consume(ConsumeProductOrderRequest request) {
    delegate.consume(request);
  }

  @Override
  public Optional<QueuedProductOrderStatus> getStatus(String id, String sub) {
    return delegate.getStatus(id, sub);
  }

  @Override
  public PrepareOrderLineResponse prepare(PrepareOrderLineRequest request) {
    return delegate.prepare(request);
  }

  @Override
  public void recoverPendingPublishes() {
    delegate.recoverPendingPublishes();
  }
}

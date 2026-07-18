package com.memecommerce.product.infra.consumer.event.service;

import com.memecommerce.product.infra.consumer.event.repository.ProductConsumerEventDdbAdapterV1;
import com.memecommerce.product.infra.consumer.event.repository.ProductSaleScheduleDdbAdapterV1;
import com.memecommerce.product.port.consumer.event.service.ProductConsumerEventServiceV1;
import com.memecommerce.product.port.consumer.event.usecase.command.ApplyProductSaleScheduleCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductConsumerEventServiceImplV1 implements ProductConsumerEventServiceV1 {
  private final ProductConsumerEventDdbAdapterV1 ddbAdapter;
  private final ProductSaleScheduleDdbAdapterV1 saleScheduleDdbAdapter;
  private final Clock clock;

  @Override
  public boolean tryMarkProcessing(String outboxId) {
    return ddbAdapter.tryMarkProcessing(outboxId, Instant.now(clock));
  }

  @Override
  public void markDone(String outboxId) {
    ddbAdapter.markDone(outboxId, Instant.now(clock));
  }

  @Override
  public void markFailed(String outboxId, String errorMessage) {
    ddbAdapter.markFailed(outboxId, errorMessage, Instant.now(clock));
  }

  @Override
  public boolean applySaleSchedule(ApplyProductSaleScheduleCommand command) {
    return saleScheduleDdbAdapter.apply(command, Instant.now(clock));
  }

}

package com.memecommerce.product.infra.consumer.event.service;

import com.memecommerce.product.infra.consumer.event.repository.ProductSaleScheduleDdbAdapterV1;
import com.memecommerce.product.port.consumer.event.service.ProductSaleScheduleCommandServiceV1;
import com.memecommerce.product.port.consumer.event.usecase.command.ApplyProductSaleScheduleCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductSaleScheduleCommandServiceImplV1
    implements ProductSaleScheduleCommandServiceV1 {

  private final ProductSaleScheduleDdbAdapterV1 saleScheduleDdbAdapter;
  private final Clock clock;

  @Override
  public boolean apply(ApplyProductSaleScheduleCommand command) {
    return saleScheduleDdbAdapter.apply(command, Instant.now(clock));
  }
}

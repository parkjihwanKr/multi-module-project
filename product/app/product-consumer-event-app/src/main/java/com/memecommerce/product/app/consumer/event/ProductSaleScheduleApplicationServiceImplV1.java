package com.memecommerce.product.app.consumer.event;

import com.memecommerce.product.contract.app.ProductSaleScheduleApplicationServiceV1;
import com.memecommerce.product.contract.event.ProductSaleScheduleMessage;
import com.memecommerce.product.port.consumer.event.service.ProductConsumerEventServiceV1;
import com.memecommerce.product.port.consumer.event.usecase.command.ApplyProductSaleScheduleCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductSaleScheduleApplicationServiceImplV1
    implements ProductSaleScheduleApplicationServiceV1 {
  private final ProductConsumerEventServiceV1 service;

  @Override
  public void consume(ProductSaleScheduleMessage message) {
    if (message == null) return;
    service.applySaleSchedule(ApplyProductSaleScheduleCommand.of(
        message.productId(), message.action(), message.saleStartAt(), message.saleEndAt()));
  }
}

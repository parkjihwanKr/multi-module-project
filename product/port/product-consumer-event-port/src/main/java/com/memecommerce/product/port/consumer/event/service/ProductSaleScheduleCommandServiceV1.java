package com.memecommerce.product.port.consumer.event.service;

import com.memecommerce.product.port.consumer.event.usecase.command.ApplyProductSaleScheduleCommand;

public interface ProductSaleScheduleCommandServiceV1 {

  boolean apply(ApplyProductSaleScheduleCommand command);
}

package com.memecommerce.product.port.stream.event.service;

import com.memecommerce.product.port.stream.event.usecase.command.RegisterProductSaleScheduleCommand;

public interface ProductSaleScheduleRegistrationServiceV1 {
  void register(RegisterProductSaleScheduleCommand command);
}

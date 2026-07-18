package com.memecommerce.product.port.consumer.event.service;

import com.memecommerce.product.port.consumer.event.usecase.command.ApplyProductSaleScheduleCommand;


public interface ProductConsumerEventServiceV1 {
  boolean tryMarkProcessing(String outboxId);
  void markDone(String outboxId);
  void markFailed(String outboxId, String errorMessage);
  boolean applySaleSchedule(ApplyProductSaleScheduleCommand command);
}

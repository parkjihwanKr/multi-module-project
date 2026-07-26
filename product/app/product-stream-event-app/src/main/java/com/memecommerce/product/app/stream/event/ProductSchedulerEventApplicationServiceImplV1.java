package com.memecommerce.product.app.stream.event;

import com.memecommerce.product.contract.app.ProductSchedulerEventApplicationServiceV1;
import com.memecommerce.product.port.stream.event.service.ProductSaleScheduleRegistrationServiceV1;
import com.memecommerce.product.port.stream.event.usecase.command.RegisterProductSaleScheduleCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductSchedulerEventApplicationServiceImplV1
    implements ProductSchedulerEventApplicationServiceV1 {

  private final ProductSaleScheduleRegistrationServiceV1 schedulerService;

  @Override
  public void register(String productId) {
    // 1) 스케줄 등록 요청 생성
    RegisterProductSaleScheduleCommand command = RegisterProductSaleScheduleCommand.of(productId);

    // 2) 판매 시작/종료 스케줄 등록
    schedulerService.register(command);
  }
}

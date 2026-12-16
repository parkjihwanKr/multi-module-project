package com.memecommerce.order.port.delivery.service;

import com.memecommerce.order.port.delivery.usecase.command.CompleteProductOrderCommand;
import com.memecommerce.order.port.delivery.usecase.result.CompleteProductOrderResult;

/** 배송사 완료 콜백으로 상품 주문을 배송 완료 처리한다. */
public interface CompleteProductOrderServiceV1 {
  CompleteProductOrderResult complete(CompleteProductOrderCommand command);
}

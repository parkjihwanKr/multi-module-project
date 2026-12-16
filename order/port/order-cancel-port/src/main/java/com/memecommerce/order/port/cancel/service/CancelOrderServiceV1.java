package com.memecommerce.order.port.cancel.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.cancel.usecase.command.CancelTxnCommand;

public interface CancelOrderServiceV1 {
  default Order cancelLines(String id) {
    throw new UnsupportedOperationException("항목 주문 취소가 구성되지 않았습니다.");
  }

  Order cancel(CancelTxnCommand command);
}

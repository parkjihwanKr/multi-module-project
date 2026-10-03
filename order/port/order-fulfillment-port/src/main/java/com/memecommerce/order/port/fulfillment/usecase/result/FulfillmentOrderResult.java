package com.memecommerce.order.port.fulfillment.usecase.result;

import com.memecommerce.order.domain.entity.Order;

public record FulfillmentOrderResult(String orderId, String status) {
  public static FulfillmentOrderResult from(Order order) {
    return new FulfillmentOrderResult(order.getId(), order.getStatus().getCode());
  }
}

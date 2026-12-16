package com.memecommerce.order.port.fulfillment.service;

import com.memecommerce.order.port.fulfillment.usecase.command.RequestProductFulfillmentCommand;
import com.memecommerce.order.port.fulfillment.usecase.command.ShipProductOrderCommand;
import com.memecommerce.order.port.fulfillment.usecase.result.FulfillmentOrderResult;

public interface FulfillmentOrderServiceV1 {
  FulfillmentOrderResult request(RequestProductFulfillmentCommand command);

  FulfillmentOrderResult ship(ShipProductOrderCommand command);
}

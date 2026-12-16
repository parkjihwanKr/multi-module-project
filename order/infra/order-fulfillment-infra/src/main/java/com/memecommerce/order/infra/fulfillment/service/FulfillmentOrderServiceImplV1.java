package com.memecommerce.order.infra.fulfillment.service;

import com.memecommerce.order.infra.fulfillment.repository.RequestProductFulfillmentOrderDdbAdapterV1;
import com.memecommerce.order.port.fulfillment.service.FulfillmentOrderServiceV1;
import com.memecommerce.order.port.fulfillment.usecase.command.RequestProductFulfillmentCommand;
import com.memecommerce.order.port.fulfillment.usecase.command.ShipProductOrderCommand;
import com.memecommerce.order.port.fulfillment.usecase.result.FulfillmentOrderResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FulfillmentOrderServiceImplV1 implements FulfillmentOrderServiceV1 {
  private final Clock clock;
  private final RequestProductFulfillmentOrderDdbAdapterV1 adapter;

  @Override
  public FulfillmentOrderResult request(RequestProductFulfillmentCommand command) {
    return FulfillmentOrderResult.from(adapter.request(command, Instant.now(clock)));
  }

  @Override
  public FulfillmentOrderResult ship(ShipProductOrderCommand command) {
    return FulfillmentOrderResult.from(adapter.ship(command, Instant.now(clock)));
  }
}

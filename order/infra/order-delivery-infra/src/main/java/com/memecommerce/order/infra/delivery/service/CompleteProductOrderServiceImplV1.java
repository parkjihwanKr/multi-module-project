package com.memecommerce.order.infra.delivery.service;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.delivery.repository.CompleteProductOrderDdbAdapterV1;
import com.memecommerce.order.port.delivery.outbound.DeliveryTrackingOutboundPort;
import com.memecommerce.order.port.delivery.service.CompleteProductOrderServiceV1;
import com.memecommerce.order.port.delivery.usecase.command.CompleteProductOrderCommand;
import com.memecommerce.order.port.delivery.usecase.query.GetDeliveryTrackingQuery;
import com.memecommerce.order.port.delivery.usecase.result.CompleteProductOrderResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CompleteProductOrderServiceImplV1 implements CompleteProductOrderServiceV1 {
  private final Clock clock;
  private final CompleteProductOrderDdbAdapterV1 adapter;
  private final DeliveryTrackingOutboundPort deliveryTrackingOutboundPort;

  @Override
  public CompleteProductOrderResult complete(CompleteProductOrderCommand command) {
    var tracking =
        deliveryTrackingOutboundPort.getTracking(
            new GetDeliveryTrackingQuery(command.getCarrierCode(), command.getTrackingNumber()));
    if (!tracking.delivered()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    return adapter.complete(command, Instant.now(clock));
  }
}

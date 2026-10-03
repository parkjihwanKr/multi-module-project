package com.memecommerce.order.infra.delivery.service;

import com.memecommerce.order.infra.delivery.repository.ConfirmProductOrderReceiptDdbAdapterV1;
import com.memecommerce.order.port.delivery.service.ConfirmProductOrderReceiptServiceV1;
import com.memecommerce.order.port.delivery.usecase.command.ConfirmProductOrderReceiptCommand;
import com.memecommerce.order.port.delivery.usecase.result.ConfirmProductOrderReceiptResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConfirmProductOrderReceiptServiceImplV1
    implements ConfirmProductOrderReceiptServiceV1 {
  private final Clock clock;
  private final ConfirmProductOrderReceiptDdbAdapterV1 adapter;

  @Override
  public ConfirmProductOrderReceiptResult confirm(ConfirmProductOrderReceiptCommand command) {
    return adapter.confirm(command, Instant.now(clock));
  }
}

package com.memecommerce.commerce.catalog.infra.ddb.service;

import com.memecommerce.commerce.catalog.infra.ddb.repository.CommerceCatalogOutboxCommandDdbAdapterV1;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxCommandOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.CreateCommerceCatalogOutboxCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogOutboxCommandOutboundPortImplV1
    implements CommerceCatalogOutboxCommandOutboundPortV1 {

  private final Clock clock;
  private final CommerceCatalogOutboxCommandDdbAdapterV1 adapter;

  @Override
  public void createOutbox(CreateCommerceCatalogOutboxCommand command) {
    adapter.createOutbox(command, Instant.now(clock));
  }
}

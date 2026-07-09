package com.memecommerce.commerce.catalog.outbox.port.export;

import com.memecommerce.commerce.catalog.outbox.port.usecase.command.CreateCommerceCatalogOutboxCommand;

public interface CommerceCatalogOutboxCommandOutboundPortV1 {
  void createOutbox(CreateCommerceCatalogOutboxCommand command);
}

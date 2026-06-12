package com.memecommerce.commerce.catalog.outbox.port.export;

import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;

public interface CommerceCatalogOutboxOutboundPortV1 {
  String serialize(SerializeProductCatalogCommand command);
  SerializeProductCatalogCommand deserialize(String payloadToJson);
  String generateId();
}

package com.memecommerce.commerce.catalog.outbox.infra.export;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.repository.CommerceCatalogOutboxRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommerceCatalogOutboxOutboundPortImplV1 implements
    CommerceCatalogOutboxOutboundPortV1 {

  private final CommerceCatalogOutboxRepositoryV1 outboxRepository;


}

package com.memecommerce.commerce.catalog.infra.search.repository;

import com.memecommerce.commerce.catalog.port.search.service.CatalogSearchDocumentIndexOutboundPortV1;
import com.memecommerce.commerce.catalog.port.search.usecase.command.UpsertCatalogSearchDocumentCommand;

public final class NoOpCatalogSearchDocumentIndexer
    implements CatalogSearchDocumentIndexOutboundPortV1 {

  @Override
  public void upsert(UpsertCatalogSearchDocumentCommand command) {
    // OpenSearch가 비활성화된 환경에서는 DynamoDB projection만 수행한다.
  }
}

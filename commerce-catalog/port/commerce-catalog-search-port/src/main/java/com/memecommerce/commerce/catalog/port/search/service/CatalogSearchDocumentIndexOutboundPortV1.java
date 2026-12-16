package com.memecommerce.commerce.catalog.port.search.service;

import com.memecommerce.commerce.catalog.port.search.usecase.command.UpsertCatalogSearchDocumentCommand;

public interface CatalogSearchDocumentIndexOutboundPortV1 {

  void upsert(UpsertCatalogSearchDocumentCommand command);
}

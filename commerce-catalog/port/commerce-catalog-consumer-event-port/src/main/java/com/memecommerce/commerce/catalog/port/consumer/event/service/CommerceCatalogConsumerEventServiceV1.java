package com.memecommerce.commerce.catalog.port.consumer.event.service;

import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.ProjectCommerceCatalogCommand;

public interface CommerceCatalogConsumerEventServiceV1 {
  void projection(ProjectCommerceCatalogCommand command);
}

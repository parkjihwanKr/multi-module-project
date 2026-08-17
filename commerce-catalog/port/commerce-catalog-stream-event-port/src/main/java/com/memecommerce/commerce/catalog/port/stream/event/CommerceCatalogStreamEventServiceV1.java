package com.memecommerce.commerce.catalog.port.stream.event;

import com.memecommerce.commerce.catalog.port.stream.event.usecase.command.ProjectCommerceCatalogCommand;

public interface CommerceCatalogStreamEventServiceV1 {
  void publish(ProjectCommerceCatalogCommand command);
}

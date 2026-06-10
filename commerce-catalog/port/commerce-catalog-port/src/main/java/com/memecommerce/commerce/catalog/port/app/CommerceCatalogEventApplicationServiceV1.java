package com.memecommerce.commerce.catalog.port.app;

import com.memecommerce.commerce.catalog.port.usecase.command.ProjectCommerceCatalogCommand;

public interface CommerceCatalogEventApplicationServiceV1 {
  void project(ProjectCommerceCatalogCommand command);
}

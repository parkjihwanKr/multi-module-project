package com.memecommerce.commerce.catalog.contract.app;

import com.memecommerce.commerce.catalog.contract.usecase.command.CommerceCatalogStreamEventCommand;

public interface CommerceCatalogStreamEventApplicationServiceV1 {
  void stream(CommerceCatalogStreamEventCommand command);
}

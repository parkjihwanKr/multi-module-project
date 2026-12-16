package com.memecommerce.commerce.catalog.port.repository;

import com.memecommerce.commerce.catalog.port.usecase.command.CommerceCatalogCommand;

public interface CommerceCatalogAtomicRepositoryV1 {
  void create(CommerceCatalogCommand command);

  void update(CommerceCatalogCommand command);

  void approve(CommerceCatalogCommand command);

  void reject(CommerceCatalogCommand command);

  void delete(CommerceCatalogCommand command);

  void restore(CommerceCatalogCommand command);
}

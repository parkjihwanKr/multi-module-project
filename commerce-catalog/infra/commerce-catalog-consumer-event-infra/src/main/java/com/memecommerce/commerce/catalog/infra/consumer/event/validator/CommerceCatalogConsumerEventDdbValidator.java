package com.memecommerce.commerce.catalog.infra.consumer.event.validator;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.CommerceCatalogCommand;

public final class CommerceCatalogConsumerEventDdbValidator {

  public void requireCommand(CommerceCatalogCommand command) {
    if (command == null)
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_COMMAND);
  }
}
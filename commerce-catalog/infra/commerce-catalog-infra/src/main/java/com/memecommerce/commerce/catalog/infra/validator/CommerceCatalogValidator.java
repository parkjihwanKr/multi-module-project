package com.memecommerce.commerce.catalog.infra.validator;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.usecase.command.CommerceCatalogCommand;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;

public final class CommerceCatalogValidator {

  public void validateGetSummaryQuery(
      GetCommerceCatalogSummaryQuery query
  ) {
    if (query == null) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_SUMMARY_QUERY
      );
    }
  }

  public void requireCommand(
      CommerceCatalogCommand command
  ) {
    if (command == null) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_COMMAND
      );
    }
  }

}

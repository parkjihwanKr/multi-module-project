package com.memecommerce.commerce.catalog.infra.validator;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.usecase.command.CommerceCatalogCommand;
import com.memecommerce.commerce.catalog.port.usecase.query.GetCommerceCatalogSummaryQuery;
import com.memecommerce.commerce.catalog.port.usecase.query.GetEmojiItemSummaryQuery;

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

  public void validateGetEmojiItemSummaryQuery(
      GetEmojiItemSummaryQuery query
  ) {
    if (query == null) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_EMOJI_ITEM_SUMMARY_QUERY
      );
    }

    if (query.getSub() == null || query.getSub().isBlank()) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_USER_SUB
      );
    }

    if (query.getType() != null
        && !CommerceCatalogType.EMOJI_ITEM.equals(query.getType())) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.INVALID_EMOJI_ITEM_CATALOG_TYPE
      );
    }
  }
}
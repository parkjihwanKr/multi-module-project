package com.memecommerce.commerce.catalog.app.policy;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.GetEmojiItemSummaryRequest;

public final class CatalogPolicies {

  public void validateGetSummaryPage(GetCommerceCatalogSummaryRequest request) {
    if (request == null)
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_SUMMARY_QUERY);
  }

  public void validateGetEmojiItemSummaryPage(GetEmojiItemSummaryRequest request) {
    if (request == null)
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_EMOJI_ITEM_SUMMARY_QUERY);

    if (request.getSub() == null || request.getSub().isBlank())
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_USER_SUB);
  }
}
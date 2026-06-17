package com.memecommerce.commerce.catalog.app.policy;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.GetEmojiItemSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.SearchCatalogsRequest;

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

  public void validateObject(SearchCatalogsRequest request) {
    if (request == null) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_OBJECTS, "SearchCatalogsRequest 객체가 필요합니다.");
    }

    boolean hasSearchCondition =
        hasText(request.getTitle())
            || request.getCategory() != null
            || (request.getTags() != null && !request.getTags().isEmpty())
            || request.getMinPrice() != null
            || request.getMaxPrice() != null;
    if (!hasSearchCondition) {
      throw new CommerceCatalogCustomException(
          CommerceCatalogExceptionCode.REQUIRED_FIELDS, "검색 조건을 하나 이상 입력해야 합니다.");
    }
  }

  private boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}
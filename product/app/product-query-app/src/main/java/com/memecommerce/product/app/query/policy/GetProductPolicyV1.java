package com.memecommerce.product.app.query.policy;

import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.product.contract.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetProductPolicyV1 {
  private final ProfanityFilter profanityFilter;

  public void validate(String name, String description) {
    validateName(name);
    validateDescription(description);
  }

  public void validateName(String name) {
    validateField(name, "상품명");
  }

  public void validateDescription(String description) {
    validateField(description, "상품 설명");
  }

  private void validateField(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      return;
    }
    if (profanityFilter.contains(value)) {
      throw new ProductCustomException(
          ProductExceptionCode.INVALID_ARGUMENT,
          fieldName + "에 비속어 또는 금지어가 포함되어 있습니다.");
    }
  }

  public void validateGetSummarizedProductPage(GetProductSummaryPageRequest request) {
    // Public/private paging is controlled by downstream query logic.
  }

  public void validateDuplicateName(String name) {
    validateName(name);
  }
}

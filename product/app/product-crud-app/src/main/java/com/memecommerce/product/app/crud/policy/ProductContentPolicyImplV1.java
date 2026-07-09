package com.memecommerce.product.app.crud.policy;

import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductContentPolicyImplV1 implements ProductContentPolicy {
  private final ProfanityFilter profanityFilter;

  @Override
  public void validate(String name, String description) {
    validateName(name);
    validateDescription(description);
  }

  @Override
  public void validateName(String name) {
    validateField(name, "상품명");
  }

  @Override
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
}

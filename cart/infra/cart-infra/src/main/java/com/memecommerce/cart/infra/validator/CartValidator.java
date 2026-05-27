package com.memecommerce.cart.infra.validator;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.port.usecase.query.GetCartSummaryPageQuery;
import java.math.BigDecimal;

public class CartValidator {

  public CartValidator(){}

  public void validateCreate(Cart cart){
    if (cart == null
        || isBlank(cart.getId())
        || isBlank(cart.getUserSub())
        || cart.getItemType() == null
        || isBlank(cart.getItemId())
        || isBlank(cart.getTitle())
        || isBlank(cart.getThumbnailImageKey())
        || cart.getQuantity() <= 0L
        || isNegative(cart.getUnitPrice())
        || isNegative(cart.getTotalPrice())
        || cart.getCreatedAt() == null
        || cart.getUpdatedAt() == null) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_FILED);
    }
  }

  public void validateGetSummaryPage(GetCartSummaryPageQuery query) {
    if (query == null
        || isBlank(query.getSub())
        || query.getPageRequest() == null) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_FILED);
    }
  }

  private boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private boolean isNegative(BigDecimal value) {
    return value == null || value.signum() < 0;
  }
}

package com.memecommerce.cart.app.policy.create;

import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.CommerceCatalogSnapshot;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import java.math.BigDecimal;

public class CreateCartPolicyImplV1 implements CreateCartPolicy {
  @Override
  public void validate(CreateCartItemRequest request, CommerceCatalogSnapshot targetSnapshot) {
    if (request == null || targetSnapshot == null)
      throw new CartCustomException(CartExceptionCode.NOT_EXIST_VALIDATE_FILE);
    if (!request.getItemId().equals(targetSnapshot.getTargetId())
        || !request.getItemType().name().equals(targetSnapshot.getTargetType()))
      throw new CartCustomException(CartExceptionCode.NOT_EXIST_TARGET_SNAPSHOT);
    if (!"ON_SALE".equals(targetSnapshot.getStatus()))
      throw new CartCustomException(CartExceptionCode.TARGET_NOT_ON_SALE);
    if (targetSnapshot.getName() == null || targetSnapshot.getName().isBlank()
        || targetSnapshot.getThumbnailImageKey() == null
        || targetSnapshot.getThumbnailImageKey().isBlank()
        || targetSnapshot.getPrice() == null
        || targetSnapshot.getPrice().compareTo(BigDecimal.ZERO) < 0)
      throw new CartCustomException(CartExceptionCode.INVALID_TARGET_SNAPSHOT);
  }
}

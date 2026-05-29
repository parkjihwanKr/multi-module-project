package com.memecommerce.cart.app.policy.create;

import com.memecommerce.cart.app.support.CartTargetSnapshot;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;

public class CreateCartPolicyImplV1 implements CreateCartPolicy{
  @Override
  public void validate(
      CreateCartItemRequest request, UserIdentitySnapshot userIdentitySnapshot,
      CartTargetSnapshot targetSnapshot){
    if (request == null || userIdentitySnapshot == null || targetSnapshot == null)
      throw new CartCustomException(CartExceptionCode.NOT_EXIST_VALIDATE_FILE);
  }
}

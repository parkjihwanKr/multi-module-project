package com.memecommerce.user.contract.app;

import com.memecommerce.user.contract.usecase.response.GetUserResponse;

public interface GetMyInfoApplicationServiceV1 {
  GetUserResponse get(String sub);
}

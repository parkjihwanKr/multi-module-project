package com.memecommerce.user.auth.contract.app;

import com.memecommerce.user.auth.contract.usecase.request.AuthCallbackRequest;
import com.memecommerce.user.auth.contract.usecase.response.AuthCallbackResponse;

public interface AuthCallbackApplicationServiceV1 {
  AuthCallbackResponse callbackHostUi(AuthCallbackRequest request);
}

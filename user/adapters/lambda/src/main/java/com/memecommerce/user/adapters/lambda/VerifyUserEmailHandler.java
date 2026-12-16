package com.memecommerce.user.adapters.lambda;

import com.memecommerce.user.contract.app.UserEmailApplicationServiceV1;
import com.memecommerce.user.wiring.UserWiring;

// POST /v1/users/me/email/verify
public final class VerifyUserEmailHandler extends UserEmailHandlerSupport {
  public VerifyUserEmailHandler() {
    this(UserWiring.emailApplicationService());
  }

  public VerifyUserEmailHandler(UserEmailApplicationServiceV1 service) {
    super(service, "verify");
  }
}

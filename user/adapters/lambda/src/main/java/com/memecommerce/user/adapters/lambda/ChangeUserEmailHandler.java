package com.memecommerce.user.adapters.lambda;

import com.memecommerce.user.contract.app.UserEmailApplicationServiceV1;
import com.memecommerce.user.wiring.UserWiring;

// PATCH /v1/users/me/email
public final class ChangeUserEmailHandler extends UserEmailHandlerSupport {
  public ChangeUserEmailHandler() {
    this(UserWiring.emailApplicationService());
  }

  public ChangeUserEmailHandler(UserEmailApplicationServiceV1 service) {
    super(service, "change");
  }
}

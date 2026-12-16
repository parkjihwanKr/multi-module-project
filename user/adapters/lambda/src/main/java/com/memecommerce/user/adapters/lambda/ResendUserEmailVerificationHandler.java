package com.memecommerce.user.adapters.lambda;

import com.memecommerce.user.contract.app.UserEmailApplicationServiceV1;
import com.memecommerce.user.wiring.UserWiring;

// POST /v1/users/me/email/resend
public final class ResendUserEmailVerificationHandler extends UserEmailHandlerSupport {
  public ResendUserEmailVerificationHandler() {
    this(UserWiring.emailApplicationService());
  }

  public ResendUserEmailVerificationHandler(UserEmailApplicationServiceV1 service) {
    super(service, "resend");
  }
}

package com.memecommerce.user.adapters.lambda;

import com.memecommerce.session.wiring.SessionWiring;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.wiring.UserWiring;

final class AuthCallbackLambdaWiring {
  private AuthCallbackLambdaWiring() {}

  static AuthApplicationServiceV1 authApplicationService() {
    return UserWiring.authApplicationService(
        SessionWiring.sessionQueryOutboundPort(),
        SessionWiring.sessionCommandOutboundPort());
  }
}

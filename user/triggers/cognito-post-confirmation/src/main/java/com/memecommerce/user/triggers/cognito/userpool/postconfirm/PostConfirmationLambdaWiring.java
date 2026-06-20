package com.memecommerce.user.triggers.cognito.userpool.postconfirm;

import com.memecommerce.user.port.app.PostConfirmationApplicationServiceV1;
import com.memecommerce.user.wiring.postconfirmation.PostConfirmationWiring;

final class PostConfirmationLambdaWiring {
  private PostConfirmationLambdaWiring() {}

  static PostConfirmationApplicationServiceV1 applicationService() {
    return PostConfirmationWiring.applicationService();
  }
}

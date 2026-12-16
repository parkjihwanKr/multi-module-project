package com.memecommerce.user.contract.app;

import com.memecommerce.user.contract.usecase.request.ChangeUserEmailRequest;
import com.memecommerce.user.contract.usecase.response.UserEmailResponse;

public interface UserEmailApplicationServiceV1 {
  UserEmailResponse change(ChangeUserEmailRequest request);
  UserEmailResponse verify(ChangeUserEmailRequest request);
  UserEmailResponse resend(ChangeUserEmailRequest request);
}

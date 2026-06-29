package com.memecommerce.user.app.cognito;

import com.memecommerce.user.auth.contract.app.PostConfirmationApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.request.PostConfirmRequest;
import com.memecommerce.user.port.auth.identity.IdentityParser;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.usecase.command.PostConfirmUserCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class PostConfirmationTriggerApplicationServiceImplV1
    implements PostConfirmationApplicationServiceV1 {

  private final UserServiceV1 userService;
  private final IdentityParser identityParser;

  @Override
  public void postConfirm(PostConfirmRequest request) {
    String providerName = identityParser.extractProviderNameOrNull(request.getIdentitiesJson());
    userService.postConfirm(PostConfirmUserCommand.from(request, providerName));
  }
}

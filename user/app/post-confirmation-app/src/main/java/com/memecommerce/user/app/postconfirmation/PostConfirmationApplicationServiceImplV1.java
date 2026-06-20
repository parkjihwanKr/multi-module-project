package com.memecommerce.user.app.postconfirmation;

import com.memecommerce.user.port.app.PostConfirmationApplicationServiceV1;
import com.memecommerce.user.port.identity.IdentityParser;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.usecase.general.command.PostConfirmUserCommand;
import com.memecommerce.user.port.usecase.general.request.PostConfirmRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class PostConfirmationApplicationServiceImplV1
    implements PostConfirmationApplicationServiceV1 {

  private final UserServiceV1 userService;
  private final IdentityParser identityParser;

  @Override
  public void postConfirm(PostConfirmRequest request) {
    String providerName = identityParser.extractProviderNameOrNull(request.getIdentitiesJson());
    userService.postConfirm(PostConfirmUserCommand.from(request, providerName));
  }
}

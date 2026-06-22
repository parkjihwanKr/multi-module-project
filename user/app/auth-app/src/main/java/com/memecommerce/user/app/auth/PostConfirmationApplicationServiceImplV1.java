package com.memecommerce.user.app.auth;

import com.memecommerce.user.auth.contract.app.PostConfirmationApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.request.PostConfirmRequest;
import com.memecommerce.user.auth.export.identity.IdentityParser;
import com.memecommerce.user.export.service.UserServiceV1;
import com.memecommerce.user.export.usecase.command.PostConfirmUserCommand;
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

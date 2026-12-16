package com.memecommerce.user.app.cognito;

import com.memecommerce.user.auth.contract.app.PostConfirmationApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.request.PostConfirmRequest;
import com.memecommerce.user.port.cognito.identity.CognitoIdentityProviderNameParser;
import com.memecommerce.user.port.cognito.service.CognitoUserAttributeCommandPort;
import com.memecommerce.user.port.cognito.usecase.command.UpdateCognitoUserAttributesCommand;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.usecase.command.PostConfirmUserCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class PostConfirmationTriggerApplicationServiceImplV1
    implements PostConfirmationApplicationServiceV1 {

  private final UserServiceV1 userService;
  private final CognitoIdentityProviderNameParser identityProviderNameParser;
  private final CognitoUserAttributeCommandPort cognitoUserAttributeCommandPort;

  @Override
  public void postConfirm(PostConfirmRequest request) {
    String providerName =
        identityProviderNameParser.extractProviderNameOrNull(request.getIdentitiesJson());
    var user = userService.postConfirm(PostConfirmUserCommand.from(request, providerName));
    String userId = hasText(user.getId()) ? user.getId() : user.getSub();
    cognitoUserAttributeCommandPort.updateCustomAttributes(
        UpdateCognitoUserAttributesCommand.of(
            request.getSub(), userId, user.getSub(), user.getRole().getAuthority(),
            user.getNickname(), user.getPubId()));
  }

  private static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}

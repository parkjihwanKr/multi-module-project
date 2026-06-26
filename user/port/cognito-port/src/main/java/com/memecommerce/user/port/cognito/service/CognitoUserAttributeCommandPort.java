package com.memecommerce.user.port.cognito.service;

import com.memecommerce.user.port.cognito.usecase.command.UpdateCognitoUserAttributesCommand;

public interface CognitoUserAttributeCommandPort {
  void updateCustomAttributes(UpdateCognitoUserAttributesCommand command);
}

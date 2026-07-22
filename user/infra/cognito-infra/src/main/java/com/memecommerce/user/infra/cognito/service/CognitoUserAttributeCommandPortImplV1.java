package com.memecommerce.user.infra.cognito.service;

import com.memecommerce.user.port.cognito.service.CognitoUserAttributeCommandPort;
import com.memecommerce.user.port.cognito.usecase.command.UpdateCognitoUserAttributesCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminUpdateUserAttributesRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;

@RequiredArgsConstructor
public class CognitoUserAttributeCommandPortImplV1
    implements CognitoUserAttributeCommandPort {

  private static final String CUSTOM_ROLE = "custom:role";
  private static final String CUSTOM_ID = "custom:id";
  private static final String CUSTOM_NICKNAME = "nickname";
  private static final String CUSTOM_PUB_ID = "custom:pubId";

  private final CognitoIdentityProviderClient cognitoClient;
  private final String userPoolId;

  @Override
  public void updateCustomAttributes(UpdateCognitoUserAttributesCommand command) {
    Objects.requireNonNull(command, "command must not be null");

    String username = trimToNull(command.getUsername());
    if (username == null) {
      throw new IllegalArgumentException("username must not be blank");
    }

    List<AttributeType> attributes = new ArrayList<>();

    addIfPresent(attributes, CUSTOM_ID, command.getId());
    addIfPresent(attributes, CUSTOM_ROLE, command.getRole());
    addIfPresent(attributes, CUSTOM_NICKNAME, command.getNickname());
    addIfPresent(attributes, CUSTOM_PUB_ID, command.getPubId());

    if (attributes.isEmpty()) {
      return;
    }

    cognitoClient.adminUpdateUserAttributes(AdminUpdateUserAttributesRequest.builder()
        .userPoolId(userPoolId)
        .username(username)
        .userAttributes(attributes)
        .build());
  }

  private static void addIfPresent(
      List<AttributeType> attributes,
      String name,
      String value
  ) {
    String normalized = trimToNull(value);
    if (normalized == null) {
      return;
    }

    attributes.add(AttributeType.builder()
        .name(name)
        .value(normalized)
        .build());
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }

    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}

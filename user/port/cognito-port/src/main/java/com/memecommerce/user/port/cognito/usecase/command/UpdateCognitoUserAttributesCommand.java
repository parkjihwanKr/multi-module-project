package com.memecommerce.user.port.cognito.usecase.command;

import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class UpdateCognitoUserAttributesCommand {

  private final String username;
  private final String id;
  private final String sub;
  private final String role;
  private final String nickname;
  private final String pubId;

  @Builder
  private UpdateCognitoUserAttributesCommand(
      String username, String id, String sub, String role, String nickname, String pubId) {
    this.username = requireText(username, "username must not be blank");
    this.id = requireText(id, "id must not be blank");
    this.sub = requireText(sub, "sub must not be blank");
    this.role = requireText(role, "role must not be blank");
    this.nickname = requireText(nickname, "nickname must not be blank");
    this.pubId = requireText(pubId, "pubId must not be blank");
  }

  public static UpdateCognitoUserAttributesCommand of(
      String username,
      String id,
      String sub,
      String role,
      String nickname,
      String pubId
  ) {
    return UpdateCognitoUserAttributesCommand.builder()
        .username(username)
        .id(id)
        .sub(sub)
        .role(role)
        .nickname(nickname)
        .pubId(pubId)
        .build();
  }

  private static String requireText(String value, String message) {
    Objects.requireNonNull(value, message);

    String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      throw new IllegalArgumentException(message);
    }

    return trimmed;
  }
}

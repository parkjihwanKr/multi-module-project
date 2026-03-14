package com.memecommerce.user.port.usecase.general.request;

import com.memecommerce.user.port.validator.UserInputValidator;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PostConfirmRequest {

  private final String sub;
  private final String email;
  private final String identitiesJson;

  @Builder
  private PostConfirmRequest(String sub, String email, String identitiesJson) {
    this.sub = UserInputValidator.normalizeRequiredSub(sub);
    this.email = UserInputValidator.normalizeRequiredEmail(email);
    this.identitiesJson = identitiesJson;
  }
}
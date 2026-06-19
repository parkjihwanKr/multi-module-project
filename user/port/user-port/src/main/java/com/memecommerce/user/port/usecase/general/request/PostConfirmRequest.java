package com.memecommerce.user.port.usecase.general.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.port.validator.UserInputValidator;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PostConfirmRequest {

  private final String sub;
  private final String email;
  private final String nickname;
  private final String name;
  private final String gender;
  private final String phoneNumber;
  private final String address;
  private final String identitiesJson;

  @Builder
  private PostConfirmRequest(
      String sub,
      String email,
      String nickname,
      String name,
      String gender,
      String phoneNumber,
      String address,
      String identitiesJson) {
    this.sub = UserInputValidator.normalizeRequiredSub(sub);
    this.email = UserInputValidator.normalizeRequiredEmail(email);
    this.nickname = trimToNull(nickname);
    this.name = trimToNull(name);
    this.gender = trimToNull(gender);
    this.phoneNumber = trimToNull(phoneNumber);
    this.address = trimToNull(address);
    this.identitiesJson = identitiesJson;
  }

  private static String trimToNull(String value) {
    return ValidationAssert.trimToNull(value);
  }
}

package com.memecommerce.user.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.auth.contract.usecase.request.PostConfirmRequest;
import com.memecommerce.user.domain.entity.Gender;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import java.util.Locale;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PostConfirmUserCommand {

  private static final String KAKAO = "KAKAO";

  private final String sub;
  private final String email;
  private final String providerName;
  private final String nickname;
  private final String name;
  private final Gender gender;
  private final String phoneNumber;
  private final String address;

  @Builder
  private PostConfirmUserCommand(
      String sub,
      String email,
      String providerName,
      String nickname,
      String name,
      String gender,
      String phoneNumber,
      String address) {
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("email", email);
    String normalizedProviderName = normalizeProviderName(providerName);
    if (!supports(normalizedProviderName)) {
      throw new UserCustomException(UserExceptionCode.UNSUPPORTED_PROVIDER);
    }

    this.sub = sub;
    this.email = email;
    this.providerName = normalizedProviderName;
    this.nickname = trimToNull(nickname);
    this.name = trimToNull(name);
    this.gender = Gender.fromExternal(gender);
    this.phoneNumber = trimToNull(phoneNumber);
    this.address = trimToNull(address);
  }

  public static PostConfirmUserCommand from(PostConfirmRequest request, String providerName) {
    Objects.requireNonNull(request, "request must not be null");
    return PostConfirmUserCommand.builder()
        .email(request.getEmail())
        .sub(request.getSub())
        .providerName(providerName)
        .nickname(request.getNickname())
        .name(request.getName())
        .gender(request.getGender())
        .phoneNumber(request.getPhoneNumber())
        .address(request.getAddress())
        .build();
  }

  public static boolean supports(String providerName) {
    return KAKAO.equals(normalizeProviderName(providerName));
  }

  private static String trimToNull(String value) {
    return ValidationAssert.trimToNull(value);
  }

  private static String normalizeProviderName(String providerName) {
    if (providerName == null || providerName.isBlank()) {
      return null;
    }
    return providerName.trim().toUpperCase(Locale.ROOT);
  }
}

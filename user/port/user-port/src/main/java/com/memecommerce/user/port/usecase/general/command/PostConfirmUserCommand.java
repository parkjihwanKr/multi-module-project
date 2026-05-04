package com.memecommerce.user.port.usecase.general.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.port.usecase.general.request.PostConfirmRequest;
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

  @Builder
  private PostConfirmUserCommand(
      String sub, String email, String providerName){
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("email", email);
    String normalizedProviderName = normalizeProviderName(providerName);
    // 현재 카카오만 지원
    if (!supports(providerName)) {
      throw new IllegalArgumentException("unsupported OAuth2 provider");
    }
    this.sub = sub;
    this.email = email;
    this.providerName = normalizedProviderName;
  }

  public static PostConfirmUserCommand from(PostConfirmRequest request, String providerName){
    Objects.requireNonNull(request, "request must not be null");
    return PostConfirmUserCommand.builder()
        .email(request.getEmail())
        .sub(request.getSub())
        .providerName(providerName)
        .build();
  }

  public static boolean supports(String providerName) {
    return KAKAO.equals(normalizeProviderName(providerName));
  }

  private static String normalizeProviderName(String providerName) {
    if (providerName == null || providerName.isBlank()) {
      return null;
    }
    return providerName.trim().toUpperCase(Locale.ROOT);
  }
}

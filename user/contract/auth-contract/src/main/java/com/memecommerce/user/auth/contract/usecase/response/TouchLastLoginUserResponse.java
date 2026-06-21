package com.memecommerce.user.auth.contract.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.domain.entity.User;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class TouchLastLoginUserResponse {

  private final String sub;
  private final String name;
  private final String lastLoginAt;

  @Builder
  private TouchLastLoginUserResponse(String sub, String name, Instant lastLoginAt){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.name = name;
    this.lastLoginAt = toIsoInstantString(lastLoginAt);
  }

  public static TouchLastLoginUserResponse from(User user){
    return TouchLastLoginUserResponse.builder()
        .sub(user.getSub())
        .name(user.getName())
        .lastLoginAt(user.getLastLoginAt())
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}

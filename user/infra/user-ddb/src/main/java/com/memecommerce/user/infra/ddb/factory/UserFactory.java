package com.memecommerce.user.infra.ddb.factory;

import com.memecommerce.user.domain.entity.Gender;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.infra.ddb.generator.PubIdGeneratorImplV1;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** 외부 모델을 도메인 모델로 변환한다. */
public class UserFactory {
  private static final String DEFAULT_DISPLAY_NAME = "아무개";

  private final PubIdGeneratorImplV1 pubIdGenerator;

  public UserFactory(PubIdGeneratorImplV1 pubIdGenerator) {
    this.pubIdGenerator = Objects.requireNonNull(pubIdGenerator);
  }

  public User draft(
      String sub,
      String email,
      String providerName,
      String nickname,
      String name,
      Gender gender,
      String phoneNumber,
      String address,
      Instant now) {
    Gender normalizedGender = gender == null ? Gender.OTHER : gender;
    String normalizedNickname = defaultIfBlank(nickname);
    String normalizedName = defaultIfBlank(name);

    return User.builder()
        .id(UUID.randomUUID().toString())
        .sub(sub)
        .email(email)
        .provider(providerName)
        .nickname(normalizedNickname)
        .name(normalizedName)
        .gender(normalizedGender)
        .phoneNumber(phoneNumber)
        .address(address)
        .pubId(pubIdGenerator.generate())
        .role(Role.USER)
        .createdAt(now)
        .updatedAt(now)
        .lastLoginAt(now)
        .build();
  }

  private static String defaultIfBlank(String value) {
    return value == null || value.isBlank() ? DEFAULT_DISPLAY_NAME : value;
  }
}

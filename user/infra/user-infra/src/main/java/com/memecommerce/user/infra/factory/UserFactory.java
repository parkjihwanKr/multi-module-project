package com.memecommerce.user.infra.factory;

import com.memecommerce.user.domain.converter.UserCreateSpec;
import com.memecommerce.user.domain.converter.UserPatchSpec;
import com.memecommerce.user.domain.entity.Gender;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.export.generator.PubIdGenerator;
import java.time.Instant;
import java.util.Objects;

/** 영속성 모델과 도메인 모델의 데이터 변환 */
public class UserFactory {
  private final PubIdGenerator pubIdGenerator;
  public UserFactory(PubIdGenerator pubIdGenerator){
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
      Instant now){
    if (gender == null) gender = Gender.OTHER;
    if (name == null) name = "아무개";
    return User.builder()
        .sub(sub)
        .email(email)
        .provider(providerName)
        .nickname(nickname)
        .name(name)
        .gender(gender)
        .phoneNumber(phoneNumber)
        .address(address)
        .pubId(pubIdGenerator.generate())
        .role(Role.USER)
        .createdAt(now)
        .updatedAt(now)
        .lastLoginAt(now)
        .build();
  }

  public static User.UserBuilder merged(
      User current, UserCreateSpec userView){
    return current.toBuilder()
        .name(userView.getName() != null ? userView.getName() : current.getName())
        .nickname(userView.getNickname() != null ? userView.getNickname() : current.getId())
        .address(userView.getAddress() != null ? userView.getAddress() : current.getAddress())
        .phoneNumber(userView.getPhoneNumber() != null ? userView.getPhoneNumber() : current.getPhoneNumber())
        .updatedAt(Instant.now());
  }

  public static User.UserBuilder merged(
      User current, UserPatchSpec spec){
    return current.toBuilder()
        .nickname(spec.getNickname() != null ? spec.getNickname() : current.getId())
        .address(spec.getAddress() != null ? spec.getAddress() : current.getAddress())
        .phoneNumber(spec.getPhoneNumber() != null ? spec.getPhoneNumber() : current.getPhoneNumber())
        .updatedAt(Instant.now());
  }

  public static User merged(User current, String status){
    return current.toBuilder()
        .status(status)
        .updatedAt(Instant.now())
        .build();
  }
}

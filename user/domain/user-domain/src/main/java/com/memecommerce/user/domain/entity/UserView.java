package com.memecommerce.user.domain.entity;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@EqualsAndHashCode
@AllArgsConstructor(access = AccessLevel.PRIVATE) // 불변 생성자
@Builder(toBuilder = true)
public class UserView {
  private final String sub;
  private final String id;
  private final String email;
  @Builder.Default
  private final String name = "Anonymous";
  @Builder.Default
  private final String phoneNumber = "default";
  @Builder.Default
  private final String nickname = "아무개";
  private final String address;
  @Builder.Default
  private final Long ver = 1L;
  private final Role role;
}


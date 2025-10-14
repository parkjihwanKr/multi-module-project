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
  private final String name;
  private final String phoneNumber;
  private final String nickname;
  private final String address;
  private final Long ver;
  // 필요하면 선택 필드에 기본값
  // @Builder.Default private final String name = "Anonymous";
}


package com.memecommerce.user.domain.converter;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.user.domain.entity.Role;
import java.util.regex.Pattern;
import lombok.Builder;
import lombok.Getter;

@Getter
public class UserCreateSpec {

  // 매우 단순한 이메일 패턴 (필요시 강화 가능)
  private static final Pattern EMAIL_PATTERN =
      Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

  // 숫자 / + / - 만 허용하는 단순 패턴 (길이도 적당히 제한)
  private static final Pattern PHONE_PATTERN =
      Pattern.compile("^[0-9+\\-]{8,20}$");

  private final String sub;
  private final String email;
  private final String name;
  private final String phoneNumber;
  private final String nickname;
  private final String address;
  private final Long ver;
  private final Role role;

  @Builder(toBuilder = true)
  private UserCreateSpec(String sub, String email, String name,
      String phoneNumber, String nickname, String address, Long ver, Role role) {

    this.sub = DomainAssert.requireNonBlank("sub", sub);

    // email: null/blank 방지 + 형식 검증
    String nonBlankEmail = DomainAssert.requireNonBlank("email", email);
    this.email = validateEmail(nonBlankEmail);
    this.name = DomainAssert.requireNonBlank("name", name);
    this.nickname = DomainAssert.requireNonBlank("nickname", nickname);
    this.phoneNumber = validatePhone(phoneNumber);
    this.address = address;
    this.ver = DomainAssert.requireNonNull("ver", ver);
    this.role = Role.USER;
  }

  private static String validateEmail(String email) {
    if (!EMAIL_PATTERN.matcher(email).matches())
      throw new IllegalArgumentException("email 형식이 올바르지 않습니다: " + email);
    return email;
  }

  private static String validatePhone(String phoneNumber) {
    if (phoneNumber == null || phoneNumber.isBlank())
      return null;
    if (!PHONE_PATTERN.matcher(phoneNumber).matches())
      throw new IllegalArgumentException("phoneNumber 형식이 올바르지 않습니다: " + phoneNumber);
    return phoneNumber;
  }
}

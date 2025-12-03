package com.memecommerce.user.domain.converter;

import com.memecommerce.common.domain.DomainAssert;
import java.util.regex.Pattern;
import lombok.Builder;
import lombok.Getter;

@Getter
public class UserPatchSpec {
  // 숫자 / + / - 만 허용하는 단순 패턴 (길이도 적당히 제한)
  private static final Pattern PHONE_PATTERN =
      Pattern.compile("^[0-9+\\-]{8,20}$");

  private final String name;
  private final String phoneNumber;
  private final String nickname;
  private final String address;

  @Builder(toBuilder = true)
  private UserPatchSpec(
      String name, String phoneNumber, String nickname, String address) {
    // email: null/blank 방지 + 형식 검증
    this.name = DomainAssert.requireNonBlank("name", name);
    this.nickname = DomainAssert.requireNonBlank("nickname", nickname);
    this.phoneNumber = validatePhone(phoneNumber);
    this.address = address;
  }

  private static String validatePhone(String phoneNumber) {
    if (phoneNumber == null || phoneNumber.isBlank())
      return null;
    if (!PHONE_PATTERN.matcher(phoneNumber).matches())
      throw new IllegalArgumentException("phoneNumber 형식이 올바르지 않습니다: " + phoneNumber);
    return phoneNumber;
  }
}

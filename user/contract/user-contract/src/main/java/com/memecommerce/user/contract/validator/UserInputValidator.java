package com.memecommerce.user.contract.validator;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.Set;
import java.util.regex.Pattern;

public final class UserInputValidator {

  private static final Pattern EMAIL_BASIC =
      Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

  private static final Set<String> ALLOWED_EMAIL_DOMAINS =
      Set.of("daum.net", "naver.com", "gmail.com");

  private static final Pattern PHONE_NUMBER_BASIC =
      Pattern.compile("^01[0-9]-?\\d{3,4}-?\\d{4}$");

  private static final int ADDRESS_MIN_LENGTH = 5;
  private static final int ADDRESS_MAX_LENGTH = 200;

  private UserInputValidator() {
  }

  public static String normalizeRequiredSub(String sub) {
    ValidationAssert.requireNonNull("sub", sub);
    ValidationAssert.requireNonBlank("sub", sub);
    return sub.trim();
  }

  public static String normalizeNullableName(String name) {
    return ValidationAssert.trimToNull(name);
  }

  public static String normalizeNullableNickname(String nickname) {
    return ValidationAssert.trimToNull(nickname);
  }

  public static String normalizeNullableGender(String gender) {
    String normalized = ValidationAssert.trimToNull(gender);
    if (normalized == null) {
      return null;
    }

    String code = normalized.toUpperCase();
    if (!Set.of("MALE", "FEMALE", "OTHER").contains(code)) {
      throw new IllegalArgumentException("invalid gender format");
    }
    return code;
  }

  public static String normalizeRequiredEmail(String email) {
    ValidationAssert.requireNonNull("email", email);
    ValidationAssert.requireNonBlank("email", email);
    return normalizeEmailInternal(email.trim());
  }

  public static String normalizeNullableEmail(String email) {
    String normalized = ValidationAssert.trimToNull(email);
    if (normalized == null) {
      return null;
    }
    return normalizeEmailInternal(normalized);
  }

  public static String normalizeNullablePhoneNumber(String phoneNumber) {
    String normalized = ValidationAssert.trimToNull(phoneNumber);
    if (normalized == null) {
      return null;
    }

    String compact = normalized.replaceAll("\\s+", "");
    if (!PHONE_NUMBER_BASIC.matcher(compact).matches()) {
      throw new IllegalArgumentException("invalid phoneNumber format");
    }
    return compact;
  }

  public static String normalizeNullableAddress(String address) {
    String normalized = ValidationAssert.trimToNull(address);
    if (normalized == null) {
      return null;
    }

    if (normalized.length() < ADDRESS_MIN_LENGTH
        || normalized.length() > ADDRESS_MAX_LENGTH) {
      throw new IllegalArgumentException("invalid address format");
    }
    return normalized;
  }

  private static String normalizeEmailInternal(String email) {
    String normalized = email.toLowerCase();

    if (!EMAIL_BASIC.matcher(normalized).matches()) {
      throw new IllegalArgumentException("invalid email format");
    }

    String domain = normalized.substring(normalized.indexOf('@') + 1);
    if (!ALLOWED_EMAIL_DOMAINS.contains(domain)) {
      throw new IllegalArgumentException("invalid email format");
    }

    return normalized;
  }
}

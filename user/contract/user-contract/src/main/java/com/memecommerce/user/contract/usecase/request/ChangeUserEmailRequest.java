package com.memecommerce.user.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class ChangeUserEmailRequest {
  private final String sub;
  private final String sessionId;
  private final String email;
  private final String code;

  private ChangeUserEmailRequest(String sub, String sessionId, String email, String code) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.sessionId = ValidationAssert.requireNonBlank("sessionId", sessionId);
    this.email = email == null ? "" : email.trim();
    this.code = code == null ? "" : code.trim();
  }

  public static ChangeUserEmailRequest change(String sub, String sessionId, String email) {
    ValidationAssert.requireNonBlank("email", email);
    if (!email.trim().matches("^[^\\s<>@]+@[^\\s<>@]+\\.[^\\s<>@]+$") || email.length() > 254)
      throw new IllegalArgumentException("이메일 주소 형식이 올바르지 않습니다.");
    return new ChangeUserEmailRequest(sub, sessionId, email, "");
  }

  public static ChangeUserEmailRequest verify(String sub, String sessionId, String email, String code) {
    ValidationAssert.requireNonBlank("code", code);
    if (!code.matches("[0-9]{6}")) throw new IllegalArgumentException("인증 코드는 6자리 숫자여야 합니다.");
    var request = change(sub, sessionId, email);
    return new ChangeUserEmailRequest(request.sub, request.sessionId, request.email, code);
  }

  public static ChangeUserEmailRequest resend(String sub, String sessionId) {
    return new ChangeUserEmailRequest(sub, sessionId, "", "");
  }
}

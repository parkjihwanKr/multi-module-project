package com.memecommerce.user.port.cognito.service;

public interface UserEmailIdentityPortV1 {
  void requireSubject(String accessToken, String sub);
  String change(String accessToken, String email);
  String resend(String accessToken);
  String verify(String accessToken, String email, String code);
}

package com.memecommerce.user.api.converter;

import com.memecommerce.user.api.dto.UserEmailRequestDto;
import com.memecommerce.user.contract.usecase.request.ChangeUserEmailRequest;

public final class UserEmailApiConverter {
  private UserEmailApiConverter() {}
  public static ChangeUserEmailRequest change(String sub, String sessionId, UserEmailRequestDto dto) {
    return ChangeUserEmailRequest.change(sub, sessionId, dto.getEmail());
  }
  public static ChangeUserEmailRequest verify(String sub, String sessionId, UserEmailRequestDto dto) {
    return ChangeUserEmailRequest.verify(sub, sessionId, dto.getEmail(), dto.getCode());
  }
  public static ChangeUserEmailRequest resend(String sub, String sessionId) {
    return ChangeUserEmailRequest.resend(sub, sessionId);
  }
}

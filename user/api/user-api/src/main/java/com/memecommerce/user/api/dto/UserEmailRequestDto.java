package com.memecommerce.user.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

@Getter
@Builder
@AllArgsConstructor
@Jacksonized
public final class UserEmailRequestDto {
  @NotBlank @Email @Size(max = 254)
  private final String email;

  @Pattern(regexp = "[0-9]{6}", message = "인증 코드는 6자리 숫자여야 합니다.")
  private final String code;
}

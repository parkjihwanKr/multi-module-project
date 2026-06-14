package com.memecommerce.payment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class PaymentRequestDto {
  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class ConfirmDto {
    @NotBlank(message = "orderId는 필수 입력값입니다.")
    private String orderId;

    @NotBlank(message = "paymentKey는 필수 입력값입니다.")
    private String paymentKey;

    @NotNull(message = "amount는 필수 입력값입니다.")
    @Positive(message = "amount는 양수만 가능합니다.")
    private Long amount;

    @Pattern(
        regexp = "^[A-Z]{3}$",
        message = "currency는 ISO-4217 형식만 가능합니다. (e.g., KRW)")
    private String currency = "KRW";
  }
}

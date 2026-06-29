package com.memecommerce.payment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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
    @NotBlank(message = "결제 대상 타입은 필수입니다.")
    private String targetType;

    @NotBlank(message = "결제 대상 ID는 필수입니다.")
    private String targetId;

    @NotBlank(message = "결제 항목 대상 ID는 필수입니다.")
    private String itemTargetId;

    @NotBlank(message = "결제 provider는 필수입니다.")
    private String providerCode;

    @NotBlank(message = "결제 키는 필수입니다.")
    @Size(max = 128, message = "결제 키는 128자 이하여야 합니다.")
    private String paymentKey;

    @NotBlank(message = "결제 금액은 필수입니다.")
    @Pattern(
        regexp = "^(0|[1-9]\\d*)(\\.\\d{1,2})?$",
        message = "결제 금액은 0 이상의 숫자이며 소수점 둘째 자리까지만 입력할 수 있습니다.")
    private String amount;

    @NotNull(message = "결제 수량은 필수입니다.")
    @Positive(message = "결제 수량은 양수만 가능합니다.")
    private Long quantity;

    @Pattern(
        regexp = "^[A-Z]{3}$",
        message = "통화는 ISO-4217 형식만 가능합니다. (e.g., KRW)")
    private String currency = "KRW";
  }
}

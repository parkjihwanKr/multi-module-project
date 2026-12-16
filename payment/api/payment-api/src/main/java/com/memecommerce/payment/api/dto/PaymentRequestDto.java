package com.memecommerce.payment.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

public class PaymentRequestDto {

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class ConfirmOrderDto {
    @NotBlank(message = "주문 ID는 필수입니다.")
    private final String orderId;

    @NotBlank(message = "결제 제공자 코드는 필수입니다.")
    private final String providerCode;

    @NotBlank(message = "결제 키는 필수입니다.")
    @Size(max = 128, message = "결제 키는 128자 이하여야 합니다.")
    private final String paymentKey;

    @Pattern(regexp = "^[A-Z]{3}$", message = "통화 코드는 ISO 4217 형식이어야 합니다.")
    @Builder.Default
    private final String currency = "KRW";
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class ConfirmDto {

    @NotBlank(message = "결제 대상 유형은 필수입니다.")
    private final String targetType;

    @NotBlank(message = "결제 대상 ID는 필수입니다.")
    private final String targetId;

    @NotBlank(message = "결제 항목 대상 ID는 필수입니다.")
    @JsonAlias("itemTargetId")
    private final String targetItemId;

    @NotBlank(message = "결제 제공자 코드는 필수입니다.")
    private final String providerCode;

    @NotBlank(message = "결제 키는 필수입니다.")
    @Size(max = 128, message = "결제 키는 128자 이하여야 합니다.")
    private final String paymentKey;

    @NotBlank(message = "결제 금액은 필수입니다.")
    @Pattern(
        regexp = "^(0|[1-9]\\d*)(\\.\\d{1,2})?$",
        message = "결제 금액은 0 이상의 숫자이며 소수점 둘째 자리까지만 입력할 수 있습니다.")
    private final String amount;

    @NotNull(message = "결제 수량은 필수입니다.")
    @Positive(message = "결제 수량은 양수만 입력할 수 있습니다.")
    private final Long quantity;

    @Pattern(regexp = "^[A-Z]{3}$", message = "통화 코드는 ISO 4217 형식의 영문 대문자 3자리여야 합니다. 예: KRW")
    @Builder.Default
    private final String currency = "KRW";
  }
}

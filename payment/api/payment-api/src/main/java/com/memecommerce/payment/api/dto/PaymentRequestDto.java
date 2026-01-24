package com.memecommerce.payment.api.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class PaymentRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {
    @NotNull(message = "dto는 필수 입력란입니다.")
    private ConfirmDto tossPaymentConfirmDto; // TossPaymentConfirm 요청 RequestDto

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConfirmDto {
      @NotBlank(message = "paymentKey는 필수 입력란입니다.")
      private String paymentKey;

      /** 결제 금액 (프런트/주문 총액과 일치) */
      @NotNull(message = "amount는 필수 입력란입니다.")
      @Positive(message = "amount는 양수만 가능합니다.")
      private Long amount;

      /** 멱등 키(중복 Confirm 방지) */
      @NotBlank(message = "idempotencyKey는 필수 입력란입니다.")
      @Size(min = 8, max = 128, message = "idempotencyKey는 최소 8, 최대 128자까지 가능합니다.")
      @Pattern(
          regexp = "^[A-Za-z0-9._:-]+$",
          message = "idempotencyKey는 아래의 문자만 가능합니다.(A-Za-z0-9 . _ : -)")
      private String idempotencyKey;

      /** 통화 (기본 KRW) */
      @Pattern(
          regexp = "^[A-Z]{3}$",
          message = "currency는 ISO-4217 입력만 가능합니다. (e.g., KRW)")
      private String currency = "KRW";
    }
  }
}

package com.memecommerce.payment.api.dto;

import jakarta.validation.constraints.Max;
import java.math.BigDecimal;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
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
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {

    @NotBlank(message = "productId는 필수 입력란입니다.")
    private String productId;

    @NotNull(message = "quantity는 필수 입력란입니다.")
    @Positive(message = "quantity는 음수, 0이면 안됩니다.")
    @Max(value = 10000, message = "quantity는 최대 10000까지 요청 가능합니다.")
    private Long quantity;

    @NotNull(message = "price는 필수 입력란입니다.")
    @Digits(integer = 12, fraction = 2,
        message = "price는 12자리까지 사용 가능합니다.")
    private BigDecimal price;

    @NotNull(message = "totalPrice는 필수 입력란입니다.")
    @Digits(integer = 14, fraction = 2,
        message = "totalPrice는 14자리까지 사용 가능합니다.")
    private BigDecimal totalPrice;

    @NotBlank(message = "provider는 필수 입력란입니다.")
    @Pattern(regexp = "(?i)TOSS", message = "provider는 현재 TOSS만 이용 가능합니다.")
    private String provider;

    @NotBlank(message = "idempotencyKey는 필수 입력란입니다.")
    @Size(min = 8, max = 128, message = "idempotencyKey 문자열 길이는 최소 8 최대 128까지 입력 가능합니다.")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$",
        message = "idempotencyKey에서 허용하는 문자열을 다음과 같습니다.(A-Za-z0-9 . _ : -)")
    private String idempotencyKey;

    private String paymentKey;

    @AssertTrue(message = "totalPrice must equal price × quantity")
    public boolean isTotalMatches() {
      if (price == null || quantity == null || totalPrice == null) return true; // 개별 필드 검증에 위임
      BigDecimal calc = price.multiply(BigDecimal.valueOf(quantity));
      return calc.compareTo(totalPrice) == 0;
    }
  }
}

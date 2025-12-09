package com.memecommerce.order.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class OrderRequestDto {

  // CreateOneDto v1
  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {

    @NotBlank(message = "orderId는 필수 입력란입니다.")
    private String orderId;

    @NotBlank(message = "productId는 필수 입력란입니다.")
    private String productId;

    @NotBlank(message = "paymentKey는 필수 입력란입니다.")
    private String paymentKey;

    @NotNull(message = "amount는 필수 입력란입니다.")
    @Positive(message = "amount는 양수만 가능합니다.")
    private Long amount;

    @NotNull(message = "quantity는 필수 입력란입니다.")
    @Positive(message = "quantity는 양수만 가능합니다.")
    private Long quantity;

    @Size(max = 32, message = "paymentMethod는 최대 32자까지 가능합니다.")
    private String paymentMethod;

    @Size(max = 32, message = "paymentProvider는 최대 32자까지 가능합니다.")
    private String paymentProvider;

    @Size(max = 255, message = "memo는 최대 255자까지 가능합니다.")
    private String memo;

    @NotBlank(message = "idempotencyKey는 필수 입력란입니다.")
    @Size(min = 8, max = 128, message = "idempotencyKey는 최소 8, 최대 128자까지 가능합니다.")
    @Pattern(
        regexp = "^[A-Za-z0-9._:-]+$",
        message = "idempotencyKey는 아래의 문자만 가능합니다.(A-Za-z0-9 . _ : -)")
    private String idempotencyKey;
  }

  // CreateOneDto v2
  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ConfirmTossPaymentAndCreateOneDto {
    // 주문 컨텍스트
    @NotBlank(message = "orderId는 필수 입력란입니다.")
    private String orderId;

    @NotBlank(message = "productId는 필수 입력란입니다.")
    private String productId;

    @NotNull(message = "quantity는 필수 입력란입니다.")
    @Positive(message = "quantity는 양수만 가능합니다.")
    private Long quantity;

    // 결제 컨텍스트 (Toss → 서버)
    @NotBlank(message = "paymentKey는 필수 입력란입니다.")
    private String paymentKey;

    @NotNull(message = "amount는 필수 입력란입니다.")
    @Positive(message = "amount는 양수만 가능합니다.")
    private Long amount;

    // 선택 필드 (실제 진실은 Toss confirm 응답 기반으로 도메인에서 결정)
    @Size(max = 32, message = "paymentMethod는 최대 32자까지 가능합니다.")
    private String paymentMethod;   // CARD, VIRTUAL_ACCOUNT ...

    @Size(max = 32, message = "paymentProvider는 최대 32자까지 가능합니다.")
    private String paymentProvider; // TOSS, KAKAO_PAY 등

    // 부가 정보
    @Size(max = 255, message = "memo는 최대 255자까지 가능합니다.")
    private String memo;

    // 멱등성
    @NotBlank(message = "idempotencyKey는 필수 입력란입니다.")
    @Size(min = 8, max = 128, message = "idempotencyKey는 최소 8, 최대 128자까지 가능합니다.")
    @Pattern(
        regexp = "^[A-Za-z0-9._:-]+$",
        message = "idempotencyKey는 아래의 문자만 가능합니다.(A-Za-z0-9 . _ : -)")
    private String idempotencyKey;
  }
}
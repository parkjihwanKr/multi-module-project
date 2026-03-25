package com.memecommerce.order.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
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

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PrepareDto {

    @NotNull(message = "productId는 필수 입력란입니다.")
    private String productId;

    @NotNull(message = "price는 필수 입력란입니다.")
    @Positive(message = "price는 양수만 가능합니다.")
    private Long price;

    @NotNull(message = "quantity는 필수 입력란입니다.")
    @Positive(message = "quantity는 양수만 가능합니다.")
    private Long quantity;

    @NotNull(message = "overwriteExisting은 필수 입력란입니다.")
    private Boolean overwriteExisting;

    @NotNull(message = "useProfileShippingInfo는 필수 입력란입니다.")
    private Boolean useProfileShippingInfo;

    @Size(max = 64, message = "recipientName은 최대 64자까지 가능합니다.")
    private String recipientName;

    @Size(max = 32, message = "recipientPhoneNumber는 최대 32자까지 가능합니다.")
    private String recipientPhoneNumber;

    @Size(max = 255, message = "recipientAddress는 최대 255자까지 가능합니다.")
    private String recipientAddress;

    @Size(max = 255, message = "shippingMemo는 최대 255자까지 가능합니다.")
    private String shippingMemo;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CheckoutDto {

    @NotNull(message = "productId는 필수 입력란입니다.")
    private String productId;

    @NotNull(message = "price는 필수 입력란입니다.")
    @Positive(message = "price는 양수만 가능합니다.")
    private Long price;

    @NotNull(message = "quantity는 필수 입력란입니다.")
    @Positive(message = "quantity는 양수만 가능합니다.")
    private Long quantity;

    @NotNull(message = "overwriteExisting은 필수 입력란입니다.")
    private Boolean overwriteExisting;

    @NotNull(message = "useProfileShippingInfo는 필수 입력란입니다.")
    private Boolean useProfileShippingInfo;

    @Size(max = 64, message = "recipientName은 최대 64자까지 가능합니다.")
    private String recipientName;

    @Size(max = 32, message = "recipientPhoneNumber는 최대 32자까지 가능합니다.")
    private String recipientPhoneNumber;

    @Size(max = 255, message = "recipientAddress는 최대 255자까지 가능합니다.")
    private String recipientAddress;

    @Size(max = 255, message = "shippingMemo는 최대 255자까지 가능합니다.")
    private String shippingMemo;
  }

  // CreateOneDto v1
  @Deprecated(since = "2026-01-24", forRemoval = true)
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

    // 확대 가능
    @JsonAlias({"KRW"})
    private String currency;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CancelOneDto {

    @NotBlank(message = "productId는 필수 입력란입니다.")
    private String productId;

    // 멱등성
    @NotBlank(message = "idempotencyKey는 필수 입력란입니다.")
    @Size(min = 8, max = 128, message = "idempotencyKey는 최소 8, 최대 128자까지 가능합니다.")
    @Pattern(
        regexp = "^[A-Za-z0-9._:-]+$",
        message = "idempotencyKey는 아래의 문자만 가능합니다.(A-Za-z0-9 . _ : -)"
    )
    private String idempotencyKey;

    // 결제 컨텍스트 (Toss → 서버)
    @NotBlank(message = "paymentKey는 필수 입력란입니다.")
    private String paymentKey;

    // 이번에 실제로 취소할 금액/수량
    @NotNull(message = "cancelAmount는 필수 입력란입니다.")
    @Positive(message = "cancelAmount는 양수만 가능합니다.")
    private Long amount;

    // ReasonCode -> Cancel Enum
    @Size(max = 32, message = "cancelReasonCode는 최대 32자까지 가능합니다.")
    private String reasonCode; // 예: USER_CHANGED_MIND

    // Cancel Details
    @Size(max = 255, message = "reason는 최대 255자까지 가능합니다.")
    private String reason;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class UpdateOneDto {

//    @NotBlank(message = "orderId는 필수 입력란입니다.")
//    private String orderId;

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

    // 확대 가능
    @JsonAlias({"KRW"})
    private String currency;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RefundDto {
    // 어떤 상품 주문에 대한 환불인지(주문 id가 path라면 productId는 보조키로 검증/조회에 사용)
    @NotBlank(message = "productId는 필수 입력란입니다.")
    private String productId;

    // 멱등성 (서버 기준 키)
    @NotBlank(message = "idempotencyKey는 필수 입력란입니다.")
    @Size(min = 8, max = 128, message = "idempotencyKey는 최소 8, 최대 128자까지 가능합니다.")
    @Pattern(
        regexp = "^[A-Za-z0-9._:-]+$",
        message = "idempotencyKey는 아래의 문자만 가능합니다.(A-Za-z0-9 . _ : -)"
    )
    private String idempotencyKey;

    // 결제 컨텍스트 (Toss 결제건 식별)
    @NotBlank(message = "paymentKey는 필수 입력란입니다.")
    private String paymentKey;

    // ReasonCode -> Refund Enum (서버에서 표준화)
    @Size(max = 32, message = "refundReasonCode는 최대 32자까지 가능합니다.")
    private String reasonCode; // 예: USER_CHANGED_MIND, OUT_OF_STOCK, SELLER_FAULT ...

    // 환불 상세 사유
    @Size(max = 255, message = "reason는 최대 255자까지 가능합니다.")
    private String reason;
  }

}
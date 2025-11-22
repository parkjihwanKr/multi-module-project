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

/**
 * Toss 결제 요청 DTO 묶음 (Confirm/Cancel/Delete)
 * - Confirm: Toss Payments Confirm API에 전달
 * - Cancel : Toss 결제 취소 API에 전달(부분/전체 취소)
 * - Delete : 내부 도메인에서 Payment 레코드/멱등 레코드 정리 등 관리용
 */
public class TossPaymentRequestDto {

  /** Confirm 요청 바디 */
  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class ConfirmDto {
    @NotBlank(message = "paymentKey는 필수 입력란입니다.")
    private String paymentKey;

    /** 주문 ID (서비스 내부 orderId) */
    @NotBlank(message = "productId는 필수 입력란입니다.")
    private String productId;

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

  /** Cancel 요청 바디 (부분/전체 취소 공용) */
  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class CancelDto {
    /** Toss 결제 키 */
    @NotBlank(message = "paymentKey는 필수 입력란입니다.")
    private String paymentKey;

    /** 취소 금액(부분 취소 지원). 전체 취소 시 결제 금액과 동일 */
    @NotNull(message = "cancelAmount는 필수 입력란입니다.")
    @Positive(message = "cancelAmount는 양수만 가능합니다.")
    private Long cancelAmount;

    /** 취소 사유 (PG 기록/정책용) */
    @NotBlank(message = "cancelReason는 필수 입력란입니다.")
    private String cancelReason;

    /** 멱등 키(중복 취소 방지) */
    @NotBlank(message = "idempotencyKey는 필수 입력란입니다.")
    @Size(min = 8, max = 128, message = "idempotencyKey는 최소 8, 최대 128자까지 가능합니다.")
    @Pattern(
        regexp = "^[A-Za-z0-9._:-]+$",
        message = "idempotencyKey는 아래의 문자만 가능합니다.(A-Za-z0-9 . _ : -)")
    private String idempotencyKey;

    /** (옵션) 통화—특별 케이스에서만 사용 */
    @Pattern(
        regexp = "^[A-Z]{3}$",
        message = "currency는 ISO-4217 입력만 가능합니다. (e.g., KRW)")
    private String currency;
  }
}

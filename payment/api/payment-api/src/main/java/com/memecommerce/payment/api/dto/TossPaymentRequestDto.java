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
 * Toss 寃곗젣 ?붿껌 DTO 臾띠쓬 (Confirm/Cancel/Delete)
 * - Confirm: Toss Payments Confirm API???꾨떖
 * - Cancel : Toss 寃곗젣 痍⑥냼 API???꾨떖(遺遺??꾩껜 痍⑥냼)
 * - Delete : ?대? ?꾨찓?몄뿉??Payment ?덉퐫??硫깅벑 ?덉퐫???뺣━ ??愿由ъ슜
 */
public class TossPaymentRequestDto {

  /** Confirm ?붿껌 諛붾뵒 */
  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class ConfirmDto {
    @NotBlank(message = "paymentKey???꾩닔 ?낅젰??낅땲??")
    private String paymentKey;

    /** 二쇰Ц ID (?쒕퉬???대? orderId) */
    @NotBlank(message = "itemTargetId???꾩닔 ?낅젰??낅땲??")
    private String itemTargetId;

    /** 寃곗젣 湲덉븸 (?꾨윴??二쇰Ц 珥앹븸怨??쇱튂) */
    @NotNull(message = "amount???꾩닔 ?낅젰??낅땲??")
    @Positive(message = "amount???묒닔留?媛?ν빀?덈떎.")
    private Long amount;

    /** 硫깅벑 ??以묐났 Confirm 諛⑹?) */
    @NotBlank(message = "idempotencyKey???꾩닔 ?낅젰??낅땲??")
    @Size(min = 8, max = 128, message = "idempotencyKey??理쒖냼 8, 理쒕? 128?먭퉴吏 媛?ν빀?덈떎.")
    @Pattern(
        regexp = "^[A-Za-z0-9._:-]+$",
        message = "idempotencyKey???꾨옒??臾몄옄留?媛?ν빀?덈떎.(A-Za-z0-9 . _ : -)")
    private String idempotencyKey;

    /** ?듯솕 (湲곕낯 KRW) */
    @Pattern(
        regexp = "^[A-Z]{3}$",
        message = "currency??ISO-4217 ?낅젰留?媛?ν빀?덈떎. (e.g., KRW)")
    private String currency = "KRW";
  }

  /** Cancel ?붿껌 諛붾뵒 (遺遺??꾩껜 痍⑥냼 怨듭슜) */
  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class CancelDto {
    /** Toss 寃곗젣 ??*/
    @NotBlank(message = "paymentKey???꾩닔 ?낅젰??낅땲??")
    private String paymentKey;

    /** 痍⑥냼 湲덉븸(遺遺?痍⑥냼 吏??. ?꾩껜 痍⑥냼 ??寃곗젣 湲덉븸怨??숈씪 */
    @NotNull(message = "cancelAmount???꾩닔 ?낅젰??낅땲??")
    @Positive(message = "cancelAmount???묒닔留?媛?ν빀?덈떎.")
    private Long cancelAmount;

    /** 痍⑥냼 ?ъ쑀 (PG 湲곕줉/?뺤콉?? */
    @NotBlank(message = "cancelReason???꾩닔 ?낅젰??낅땲??")
    private String cancelReason;

    /** 硫깅벑 ??以묐났 痍⑥냼 諛⑹?) */
    @NotBlank(message = "idempotencyKey???꾩닔 ?낅젰??낅땲??")
    @Size(min = 8, max = 128, message = "idempotencyKey??理쒖냼 8, 理쒕? 128?먭퉴吏 媛?ν빀?덈떎.")
    @Pattern(
        regexp = "^[A-Za-z0-9._:-]+$",
        message = "idempotencyKey???꾨옒??臾몄옄留?媛?ν빀?덈떎.(A-Za-z0-9 . _ : -)")
    private String idempotencyKey;

    /** (?듭뀡) ?듯솕?뷀듅蹂?耳?댁뒪?먯꽌留??ъ슜 */
    @Pattern(
        regexp = "^[A-Z]{3}$",
        message = "currency??ISO-4217 ?낅젰留?媛?ν빀?덈떎. (e.g., KRW)")
    private String currency;
  }
}

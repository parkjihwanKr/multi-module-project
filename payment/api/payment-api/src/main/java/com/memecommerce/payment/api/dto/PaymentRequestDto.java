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
import lombok.NoArgsConstructor;

public class PaymentRequestDto {
  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class ConfirmDto {
    @NotBlank(message = "寃곗젣 ?????낆? ?꾩닔?낅땲??")
    private String targetType;

    @NotBlank(message = "寃곗젣 ???ID???꾩닔?낅땲??")
    private String targetId;

    @NotBlank(message = "寃곗젣 ??ぉ ???ID???꾩닔?낅땲??")
    @JsonAlias("itemTargetId")
    private String targetItemId;

    @NotBlank(message = "寃곗젣 provider???꾩닔?낅땲??")
    private String providerCode;

    @NotBlank(message = "寃곗젣 ?ㅻ뒗 ?꾩닔?낅땲??")
    @Size(max = 128, message = "寃곗젣 ?ㅻ뒗 128???댄븯?ъ빞 ?⑸땲??")
    private String paymentKey;

    @NotBlank(message = "寃곗젣 湲덉븸? ?꾩닔?낅땲??")
    @Pattern(
        regexp = "^(0|[1-9]\\d*)(\\.\\d{1,2})?$",
        message = "寃곗젣 湲덉븸? 0 ?댁긽???レ옄?대ŉ ?뚯닔???섏㎏ ?먮━源뚯?留??낅젰?????덉뒿?덈떎.")
    private String amount;

    @NotNull(message = "寃곗젣 ?섎웾? ?꾩닔?낅땲??")
    @Positive(message = "寃곗젣 ?섎웾? ?묒닔留?媛?ν빀?덈떎.")
    private Long quantity;

    @Pattern(
        regexp = "^[A-Z]{3}$",
        message = "?듯솕??ISO-4217 ?뺤떇留?媛?ν빀?덈떎. (e.g., KRW)")
    private String currency = "KRW";
  }
}

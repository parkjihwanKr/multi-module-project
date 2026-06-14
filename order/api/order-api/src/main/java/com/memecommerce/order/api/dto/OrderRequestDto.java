package com.memecommerce.order.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class OrderRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateFromCartDto {
    @NotNull(message = "?λ컮援щ땲 ??ぉ ID 紐⑸줉? ?꾩닔?낅땲??")
    @Size(min = 1, message = "?λ컮援щ땲 ??ぉ? 1媛??댁긽?댁뼱???⑸땲??")
    private List<@NotBlank(message = "?λ컮援щ땲 ??ぉ ID???꾩닔?낅땲??") String> cartItemIds;
    @NotNull(message = "?꾨줈??諛곗넚吏 ?뺣낫 ?ъ슜 ?щ????꾩닔?낅땲??")
    private Boolean useProfileShippingInfo;
    @Size(max = 64, message = "?섎졊???대쫫? 64???댄븯?ъ빞 ?⑸땲??")
    private String recipientName;
    @Size(max = 32, message = "?섎졊???꾪솕踰덊샇??32???댄븯?ъ빞 ?⑸땲??")
    private String recipientPhoneNumber;
    @Size(max = 255, message = "?섎졊??二쇱냼??255???댄븯?ъ빞 ?⑸땲??")
    private String recipientAddress;
    @Size(max = 255, message = "諛곗넚 硫붾え??255???댄븯?ъ빞 ?⑸땲??")
    private String shippingMemo;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PrepareDto {
    @NotNull(message = "?곹뭹 ID???꾩닔?낅땲??")
    private String targetId;
    @NotNull(message = "?곹뭹 ??낆? ?꾩닔?낅땲??")
    private String targetType;
    @NotNull(message = "媛寃⑹? ?꾩닔?낅땲??")
    private String price;
    @NotNull(message = "?섎웾? ?꾩닔?낅땲??")
    @Positive(message = "?섎웾? 0蹂대떎 而ㅼ빞 ?⑸땲??")
    private Long quantity;
    @NotNull(message = "湲곗〈 二쇰Ц ??뼱?곌린 ?щ????꾩닔?낅땲??")
    private Boolean overwriteExisting;
    @NotNull(message = "?꾨줈??諛곗넚吏 ?뺣낫 ?ъ슜 ?щ????꾩닔?낅땲??")
    private Boolean useProfileShippingInfo;
    @Size(max = 64, message = "?섎졊???대쫫? 64???댄븯?ъ빞 ?⑸땲??")
    private String recipientName;
    @Size(max = 32, message = "?섎졊???꾪솕踰덊샇??32???댄븯?ъ빞 ?⑸땲??")
    private String recipientPhoneNumber;
    @Size(max = 255, message = "?섎졊??二쇱냼??255???댄븯?ъ빞 ?⑸땲??")
    private String recipientAddress;
    @Size(max = 255, message = "諛곗넚 硫붾え??255???댄븯?ъ빞 ?⑸땲??")
    private String shippingMemo;
  }

  @Deprecated(since = "2026-01-24", forRemoval = true)
  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {
    @NotBlank(message = "二쇰Ц ID???꾩닔?낅땲??")
    private String orderId;
    @NotBlank(message = "?곹뭹 ID???꾩닔?낅땲??")
    private String productId;
    @NotBlank(message = "寃곗젣 ?ㅻ뒗 ?꾩닔?낅땲??")
    private String paymentKey;
    @NotNull(message = "湲덉븸? ?꾩닔?낅땲??")
    @Positive(message = "湲덉븸? 0蹂대떎 而ㅼ빞 ?⑸땲??")
    private Long amount;
    @NotNull(message = "?섎웾? ?꾩닔?낅땲??")
    @Positive(message = "?섎웾? 0蹂대떎 而ㅼ빞 ?⑸땲??")
    private Long quantity;
    @Size(max = 32, message = "寃곗젣 ?섎떒? 32???댄븯?ъ빞 ?⑸땲??")
    private String paymentMethod;
    @Size(max = 32, message = "寃곗젣 ?쒓났?먮뒗 32???댄븯?ъ빞 ?⑸땲??")
    private String paymentProvider;
    @Size(max = 255, message = "硫붾え??255???댄븯?ъ빞 ?⑸땲??")
    private String memo;
    @NotBlank(message = "硫깅벑 ?ㅻ뒗 ?꾩닔?낅땲??")
    @Size(min = 8, max = 128, message = "硫깅벑 ?ㅻ뒗 8???댁긽 128???댄븯?ъ빞 ?⑸땲??")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "硫깅벑 ???뺤떇???щ컮瑜댁? ?딆뒿?덈떎.")
    private String idempotencyKey;
    @JsonAlias({"KRW"})
    private String currency;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CancelOneDto {
    @NotBlank(message = "?곹뭹 ID???꾩닔?낅땲??")
    private String targetId;
    @NotNull(message = "?곹뭹 ??낆? ?꾩닔?낅땲??")
    private String targetType;
    @NotBlank(message = "硫깅벑 ?ㅻ뒗 ?꾩닔?낅땲??")
    @Size(min = 8, max = 128, message = "硫깅벑 ?ㅻ뒗 8???댁긽 128???댄븯?ъ빞 ?⑸땲??")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "硫깅벑 ???뺤떇???щ컮瑜댁? ?딆뒿?덈떎.")
    private String idempotencyKey;
    @Size(max = 32, message = "痍⑥냼 ?ъ쑀 肄붾뱶??32???댄븯?ъ빞 ?⑸땲??")
    private String reasonCode;
    @Size(max = 255, message = "?ъ쑀??255???댄븯?ъ빞 ?⑸땲??")
    private String reason;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchOneDto {
    @NotBlank(message = "?곹뭹 ID???꾩닔?낅땲??")
    private String targetId;
    @NotNull(message = "?곹뭹 ??낆? ?꾩닔?낅땲??")
    private String targetType;
    @NotBlank(message = "寃곗젣 ?ㅻ뒗 ?꾩닔?낅땲??")
    private String paymentKey;
    @NotNull(message = "湲덉븸? ?꾩닔?낅땲??")
    @Positive(message = "湲덉븸? 0蹂대떎 而ㅼ빞 ?⑸땲??")
    private Long amount;
    @NotNull(message = "?섎웾? ?꾩닔?낅땲??")
    @Positive(message = "?섎웾? 0蹂대떎 而ㅼ빞 ?⑸땲??")
    private Long quantity;
    @Size(max = 32, message = "寃곗젣 ?섎떒? 32???댄븯?ъ빞 ?⑸땲??")
    private String paymentMethod;
    @Size(max = 32, message = "寃곗젣 ?쒓났?먮뒗 32???댄븯?ъ빞 ?⑸땲??")
    private String paymentProvider;
    @Size(max = 255, message = "硫붾え??255???댄븯?ъ빞 ?⑸땲??")
    private String memo;
    @NotBlank(message = "硫깅벑 ?ㅻ뒗 ?꾩닔?낅땲??")
    @Size(min = 8, max = 128, message = "硫깅벑 ?ㅻ뒗 8???댁긽 128???댄븯?ъ빞 ?⑸땲??")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "硫깅벑 ???뺤떇???щ컮瑜댁? ?딆뒿?덈떎.")
    private String idempotencyKey;
    @JsonAlias({"KRW"})
    private String currency;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RefundDto {
    @NotBlank(message = "?곹뭹 ID???꾩닔?낅땲??")
    private String targetId;
    @NotBlank(message = "硫깅벑 ?ㅻ뒗 ?꾩닔?낅땲??")
    @Size(min = 8, max = 128, message = "硫깅벑 ?ㅻ뒗 8???댁긽 128???댄븯?ъ빞 ?⑸땲??")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "硫깅벑 ???뺤떇???щ컮瑜댁? ?딆뒿?덈떎.")
    private String idempotencyKey;
    @NotBlank(message = "寃곗젣 ?ㅻ뒗 ?꾩닔?낅땲??")
    private String paymentKey;
    @Size(max = 32, message = "?섎텋 ?ъ쑀 肄붾뱶??32???댄븯?ъ빞 ?⑸땲??")
    private String reasonCode;
    @Size(max = 255, message = "?ъ쑀??255???댄븯?ъ빞 ?⑸땲??")
    private String reason;
  }
}

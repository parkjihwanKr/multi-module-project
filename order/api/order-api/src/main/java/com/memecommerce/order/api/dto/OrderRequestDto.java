package com.memecommerce.order.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

public class OrderRequestDto {

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class CompleteProductOrderWebhookDto {
    @NotBlank(message = "택배사 코드는 필수입니다.")
    @Pattern(regexp = "^[A-Za-z0-9_-]{2,32}$", message = "택배사 코드 형식이 올바르지 않습니다.")
    private final String carrierCode;

    @NotBlank(message = "운송장 번호는 필수입니다.")
    @Size(min = 6, max = 64, message = "운송장 번호는 6자 이상 64자 이하여야 합니다.")
    @Pattern(regexp = "^[A-Za-z0-9-]+$", message = "운송장 번호 형식이 올바르지 않습니다.")
    private final String trackingNumber;

    @NotBlank(message = "배송사 이벤트 ID는 필수입니다.")
    @Size(min = 8, max = 128, message = "배송사 이벤트 ID는 8자 이상 128자 이하여야 합니다.")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "배송사 이벤트 ID 형식이 올바르지 않습니다.")
    private final String providerEventId;

    @NotBlank(message = "배송 완료 이벤트 발생 시각은 필수입니다.")
    @Pattern(
        regexp = "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(?:\\.\\d{1,9})?Z$",
        message = "배송 완료 이벤트 발생 시각은 ISO-8601 UTC 형식이어야 합니다.")
    private final String occurredAt;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class CreateFromCartDto {
    @NotNull(message = "장바구니 항목 ID 목록은 필수입니다.")
    @Size(min = 1, message = "장바구니 항목은 1개 이상이어야 합니다.")
    private final List<@NotBlank(message = "장바구니 항목 ID는 필수입니다.") String> cartItemIds;

    @NotNull(message = "프로필 배송지 정보 사용 여부는 필수입니다.")
    private final Boolean useProfileShippingInfo;

    @Size(max = 64, message = "수령인 이름은 64자 이하여야 합니다.")
    private final String recipientName;

    @Size(max = 32, message = "수령인 전화번호는 32자 이하여야 합니다.")
    private final String recipientPhoneNumber;

    @Size(max = 255, message = "수령인 주소는 255자 이하여야 합니다.")
    private final String recipientAddress;

    @Size(max = 255, message = "배송 메모는 255자 이하여야 합니다.")
    private final String shippingMemo;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class PrepareDto {
    private final String targetItemColor;
    private final String targetItemSize;

    @NotNull(message = "상품 ID는 필수입니다.")
    private final String targetId;

    @NotNull(message = "상품 타입은 필수입니다.")
    private final String targetType;

    @NotNull(message = "가격은 필수입니다.")
    private final String price;

    @NotNull(message = "수량은 필수입니다.")
    @Positive(message = "수량은 0보다 커야 합니다.")
    private final Long quantity;

    @NotNull(message = "기존 주문 덮어쓰기 여부는 필수입니다.")
    private final Boolean overwriteExisting;

    @NotNull(message = "프로필 배송지 정보 사용 여부는 필수입니다.")
    private final Boolean useProfileShippingInfo;

    @Size(max = 64, message = "수령인 이름은 64자 이하여야 합니다.")
    private final String recipientName;

    @Size(max = 32, message = "수령인 전화번호는 32자 이하여야 합니다.")
    private final String recipientPhoneNumber;

    @Size(max = 255, message = "수령인 주소는 255자 이하여야 합니다.")
    private final String recipientAddress;

    @Size(max = 255, message = "배송 메모는 255자 이하여야 합니다.")
    private final String shippingMemo;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class BurstPrepareProductDto {
    @NotBlank(message = "상품 ID는 필수입니다.")
    private final String productId;

    @NotBlank(message = "가격은 필수입니다.")
    private final String unitPrice;

    @NotNull(message = "수량은 필수입니다.")
    @Min(value = 1, message = "수량은 1개 이상이어야 합니다.")
    @Max(value = 2, message = "수량은 최대 2개입니다.")
    private final Long quantity;

    @Pattern(regexp = "PRODUCT", message = "타임세일은 PRODUCT만 주문할 수 있습니다.")
    private final String targetType;
    private final String targetItemColor;
    private final String targetItemSize;

    @NotNull(message = "프로필 배송지 정보 사용 여부는 필수입니다.")
    private final Boolean useProfileShippingInfo;

    @Size(max = 64)
    private final String recipientName;

    @Size(max = 32)
    private final String recipientPhoneNumber;

    @Size(max = 255)
    private final String recipientAddress;

    @Size(max = 255)
    private final String shippingMemo;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class BurstPrepareEmojiItemDto {
    @NotBlank(message = "이모지 아이템 ID는 필수입니다.")
    private final String emojiItemId;

    @NotBlank(message = "가격은 필수입니다.")
    private final String unitPrice;

    // Quantity는 무조건 한 개만 주문 가능
    @NotNull(message = "수량은 필수입니다.")
    @Min(value = 1, message = "수량은 1개여야합니다.")
    @Max(value = 1, message = "수량은 1개여야합니다.")
    private final Long quantity;

    @NotBlank(message = "이모지 아이템 유형은 필수입니다.")
    @Pattern(regexp = "EMOJI|MEME_EMOJI", message = "EMOJI 또는 MEME_EMOJI만 주문할 수 있습니다.")
    private final String targetType;

    @Size(max = 64)
    private final String recipientName;

    @Size(max = 32)
    private final String recipientPhoneNumber;

    @Size(max = 255)
    private final String recipientAddress;

    @Size(max = 255)
    private final String shippingMemo;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class PrepareLineDto {
    @NotNull(message = "주문 항목은 필수입니다.")
    @Size(min = 1, max = 20, message = "주문 항목은 1개 이상 20개 이하여야 합니다.")
    private final List<@Valid TargetItemDto> items;

    @NotNull(message = "프로필 배송지 정보 사용 여부는 필수입니다.")
    private final Boolean useProfileShippingInfo;

    @Size(max = 64, message = "수령인 이름은 64자 이하여야 합니다.")
    private final String recipientName;

    @Size(max = 32, message = "수령인 전화번호는 32자 이하여야 합니다.")
    private final String recipientPhoneNumber;

    @Size(max = 255, message = "수령인 주소는 255자 이하여야 합니다.")
    private final String recipientAddress;

    @Size(max = 255, message = "배송 메모는 255자 이하여야 합니다.")
    private final String shippingMemo;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class TargetItemDto {
    private final String targetItemColor;
    private final String targetItemSize;
    private final String cartItemId;

    @NotBlank(message = "상품 ID는 필수입니다.")
    private final String targetId;

    @NotBlank(message = "상품 타입은 필수입니다.")
    private final String targetType;

    @NotBlank(message = "가격은 필수입니다.")
    private final String unitPrice;

    @NotNull(message = "수량은 필수입니다.")
    @Positive(message = "수량은 0보다 커야 합니다.")
    private final Long quantity;
  }

  @Deprecated(since = "2026-01-24", forRemoval = true)
  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class CreateOneDto {
    @NotBlank(message = "주문 ID는 필수입니다.")
    private final String orderId;

    @NotBlank(message = "상품 ID는 필수입니다.")
    private final String targetId;

    @NotBlank(message = "상품 타입은 필수입니다.")
    private final String targetType;

    @NotBlank(message = "결제 키는 필수입니다.")
    private final String paymentKey;

    @NotNull(message = "금액은 필수입니다.")
    @Positive(message = "금액은 0보다 커야 합니다.")
    private final Long amount;

    @NotNull(message = "수량은 필수입니다.")
    @Positive(message = "수량은 0보다 커야 합니다.")
    private final Long quantity;

    @Size(max = 32, message = "결제 수단은 32자 이하여야 합니다.")
    private final String paymentMethod;

    @Size(max = 32, message = "결제 제공자는 32자 이하여야 합니다.")
    private final String paymentProvider;

    @Size(max = 255, message = "메모는 255자 이하여야 합니다.")
    private final String memo;

    @NotBlank(message = "멱등 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등 키는 8자 이상 128자 이하여야 합니다.")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "멱등 키 형식이 올바르지 않습니다.")
    private final String idempotencyKey;

    @JsonAlias({"KRW"})
    private final String currency;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class CancelOneDto {
    @NotBlank(message = "상품 ID는 필수입니다.")
    private final String targetId;

    @NotNull(message = "상품 타입은 필수입니다.")
    private final String targetType;

    @NotBlank(message = "멱등 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등 키는 8자 이상 128자 이하여야 합니다.")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "멱등 키 형식이 올바르지 않습니다.")
    private final String idempotencyKey;

    @Size(max = 32, message = "취소 사유 코드는 32자 이하여야 합니다.")
    private final String reasonCode;

    @Size(max = 255, message = "사유는 255자 이하여야 합니다.")
    private final String reason;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class SellerCancelProductDto {
    @NotBlank(message = "멱등 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등 키는 8자 이상 128자 이하여야 합니다.")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "멱등 키 형식이 올바르지 않습니다.")
    private final String idempotencyKey;

    @NotBlank(message = "판매자 취소 사유는 필수입니다.")
    @Size(max = 255, message = "판매자 취소 사유는 255자 이하여야 합니다.")
    private final String reason;

    @Size(max = 32, message = "취소 사유 코드는 32자 이하여야 합니다.")
    private final String reasonCode;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class PatchOneDto {
    @NotBlank(message = "상품 ID는 필수입니다.")
    private final String targetId;

    @NotNull(message = "상품 타입은 필수입니다.")
    private final String targetType;

    @NotBlank(message = "결제 키는 필수입니다.")
    private final String paymentKey;

    @NotNull(message = "금액은 필수입니다.")
    @Positive(message = "금액은 0보다 커야 합니다.")
    private final Long amount;

    @NotNull(message = "수량은 필수입니다.")
    @Positive(message = "수량은 0보다 커야 합니다.")
    private final Long quantity;

    @Size(max = 32, message = "결제 수단은 32자 이하여야 합니다.")
    private final String paymentMethod;

    @Size(max = 32, message = "결제 제공자는 32자 이하여야 합니다.")
    private final String paymentProvider;

    @Size(max = 255, message = "메모는 255자 이하여야 합니다.")
    private final String memo;

    @NotBlank(message = "멱등 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등 키는 8자 이상 128자 이하여야 합니다.")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "멱등 키 형식이 올바르지 않습니다.")
    private final String idempotencyKey;

    @JsonAlias({"KRW"})
    private final String currency;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class RefundDto {
    private final String targetType;

    @NotBlank(message = "상품 ID는 필수입니다.")
    private final String targetId;

    @NotBlank(message = "멱등 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등 키는 8자 이상 128자 이하여야 합니다.")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "멱등 키 형식이 올바르지 않습니다.")
    private final String idempotencyKey;

    @NotBlank(message = "결제 키는 필수입니다.")
    private final String paymentKey;

    @Size(max = 32, message = "환불 사유 코드는 32자 이하여야 합니다.")
    private final String reasonCode;

    @Size(max = 255, message = "사유는 255자 이하여야 합니다.")
    private final String reason;
  }
}

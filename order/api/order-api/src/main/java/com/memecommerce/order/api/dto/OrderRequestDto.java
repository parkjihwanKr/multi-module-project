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
    @NotNull(message = "장바구니 항목 ID 목록은 필수입니다.")
    @Size(min = 1, message = "장바구니 항목은 1개 이상이어야 합니다.")
    private List<@NotBlank(message = "장바구니 항목 ID는 필수입니다.") String> cartItemIds;

    @NotNull(message = "프로필 배송지 정보 사용 여부는 필수입니다.")
    private Boolean useProfileShippingInfo;

    @Size(max = 64, message = "수령인 이름은 64자 이하여야 합니다.")
    private String recipientName;

    @Size(max = 32, message = "수령인 전화번호는 32자 이하여야 합니다.")
    private String recipientPhoneNumber;

    @Size(max = 255, message = "수령인 주소는 255자 이하여야 합니다.")
    private String recipientAddress;

    @Size(max = 255, message = "배송 메모는 255자 이하여야 합니다.")
    private String shippingMemo;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PrepareDto {
    @NotNull(message = "상품 ID는 필수입니다.")
    private String targetId;

    @NotNull(message = "상품 타입은 필수입니다.")
    private String targetType;

    @NotNull(message = "가격은 필수입니다.")
    private String price;

    @NotNull(message = "수량은 필수입니다.")
    @Positive(message = "수량은 0보다 커야 합니다.")
    private Long quantity;

    @NotNull(message = "기존 주문 덮어쓰기 여부는 필수입니다.")
    private Boolean overwriteExisting;

    @NotNull(message = "프로필 배송지 정보 사용 여부는 필수입니다.")
    private Boolean useProfileShippingInfo;

    @Size(max = 64, message = "수령인 이름은 64자 이하여야 합니다.")
    private String recipientName;

    @Size(max = 32, message = "수령인 전화번호는 32자 이하여야 합니다.")
    private String recipientPhoneNumber;

    @Size(max = 255, message = "수령인 주소는 255자 이하여야 합니다.")
    private String recipientAddress;

    @Size(max = 255, message = "배송 메모는 255자 이하여야 합니다.")
    private String shippingMemo;
  }

  @Deprecated(since = "2026-01-24", forRemoval = true)
  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {
    @NotBlank(message = "주문 ID는 필수입니다.")
    private String orderId;

    @NotBlank(message = "상품 ID는 필수입니다.")
    private String targetId;

    @NotBlank(message = "?곹뭹 ??낆? ?꾩닔?낅땲??")
    private String targetType;

    @NotBlank(message = "결제 키는 필수입니다.")
    private String paymentKey;

    @NotNull(message = "금액은 필수입니다.")
    @Positive(message = "금액은 0보다 커야 합니다.")
    private Long amount;

    @NotNull(message = "수량은 필수입니다.")
    @Positive(message = "수량은 0보다 커야 합니다.")
    private Long quantity;

    @Size(max = 32, message = "결제 수단은 32자 이하여야 합니다.")
    private String paymentMethod;

    @Size(max = 32, message = "결제 제공자는 32자 이하여야 합니다.")
    private String paymentProvider;

    @Size(max = 255, message = "메모는 255자 이하여야 합니다.")
    private String memo;

    @NotBlank(message = "멱등 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등 키는 8자 이상 128자 이하여야 합니다.")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "멱등 키 형식이 올바르지 않습니다.")
    private String idempotencyKey;

    @JsonAlias({"KRW"})
    private String currency;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CancelOneDto {
    @NotBlank(message = "상품 ID는 필수입니다.")
    private String targetId;

    @NotNull(message = "상품 타입은 필수입니다.")
    private String targetType;

    @NotBlank(message = "멱등 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등 키는 8자 이상 128자 이하여야 합니다.")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "멱등 키 형식이 올바르지 않습니다.")
    private String idempotencyKey;

    @Size(max = 32, message = "취소 사유 코드는 32자 이하여야 합니다.")
    private String reasonCode;

    @Size(max = 255, message = "사유는 255자 이하여야 합니다.")
    private String reason;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchOneDto {
    @NotBlank(message = "상품 ID는 필수입니다.")
    private String targetId;

    @NotNull(message = "상품 타입은 필수입니다.")
    private String targetType;

    @NotBlank(message = "결제 키는 필수입니다.")
    private String paymentKey;

    @NotNull(message = "금액은 필수입니다.")
    @Positive(message = "금액은 0보다 커야 합니다.")
    private Long amount;

    @NotNull(message = "수량은 필수입니다.")
    @Positive(message = "수량은 0보다 커야 합니다.")
    private Long quantity;

    @Size(max = 32, message = "결제 수단은 32자 이하여야 합니다.")
    private String paymentMethod;

    @Size(max = 32, message = "결제 제공자는 32자 이하여야 합니다.")
    private String paymentProvider;

    @Size(max = 255, message = "메모는 255자 이하여야 합니다.")
    private String memo;

    @NotBlank(message = "멱등 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등 키는 8자 이상 128자 이하여야 합니다.")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "멱등 키 형식이 올바르지 않습니다.")
    private String idempotencyKey;

    @JsonAlias({"KRW"})
    private String currency;
  }

  // 테스트
  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RefundDto {
    private String targetType;

    @NotBlank(message = "상품 ID는 필수입니다.")
    private String targetId;

    @NotBlank(message = "멱등 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등 키는 8자 이상 128자 이하여야 합니다.")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "멱등 키 형식이 올바르지 않습니다.")
    private String idempotencyKey;

    @NotBlank(message = "결제 키는 필수입니다.")
    private String paymentKey;

    @Size(max = 32, message = "환불 사유 코드는 32자 이하여야 합니다.")
    private String reasonCode;

    @Size(max = 255, message = "사유는 255자 이하여야 합니다.")
    private String reason;
  }
}

package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.ProductInventoryKey;
import com.memecommerce.order.contract.support.OrderContractAssert;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PrepareOrderLineRequest {
  private final String orderedSub;
  private final String idempotencyKey;
  private final List<Item> items;
  private final Boolean useProfileShippingInfo;
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;
  private final String requestBody;

  @Builder
  private PrepareOrderLineRequest(
      String orderedSub,
      String idempotencyKey,
      List<Item> items,
      Boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo,
      String requestBody) {
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.idempotencyKey =
        OrderContractAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonNull("items", items);
    if (items.isEmpty() || items.size() > 20) {
      throw new IllegalArgumentException("items must not be empty");
    }
    this.items = List.copyOf(items);
    this.useProfileShippingInfo =
        ValidationAssert.requireNonNull("useProfileShippingInfo", useProfileShippingInfo);

    // PRODUCT 상품 주문에 의해서는 배송지를 따로 받는다.
    boolean requiresShipping =
        this.items.stream().anyMatch(item -> "PRODUCT".equals(item.targetType));

    // 주문 계약 정책은 emoji/meme-emoji/meme-emoji-registration/promotion-registration은 기본 정보를 받아서 처리한다.
    if (!requiresShipping) {
      this.recipientName = OrderContractAssert.trimToNull(recipientName);
      this.recipientPhoneNumber = OrderContractAssert.trimToNull(recipientPhoneNumber);
      this.recipientAddress = OrderContractAssert.trimToNull(recipientAddress);
    } else if (Boolean.TRUE.equals(useProfileShippingInfo)) {
      this.recipientName = OrderContractAssert.trimToNull(recipientName);
      this.recipientPhoneNumber = OrderContractAssert.trimToNull(recipientPhoneNumber);
      this.recipientAddress = OrderContractAssert.trimToNull(recipientAddress);
    } else {
      this.recipientName = ValidationAssert.requireNonBlank("recipientName", recipientName);
      this.recipientPhoneNumber =
          ValidationAssert.requireNonBlank("recipientPhoneNumber", recipientPhoneNumber);
      this.recipientAddress =
          ValidationAssert.requireNonBlank("recipientAddress", recipientAddress);
    }

    this.shippingMemo = OrderContractAssert.trimToNull(shippingMemo);
    this.requestBody = requestBody;
  }

  public static PrepareOrderLineRequest of(
      String orderedSub, String idempotencyKey, List<Item> items, Boolean useProfileShippingInfo,
      String recipientName, String recipientPhoneNumber, String recipientAddress, String shippingMemo) {
    // 동기 주문은 큐 발행용 원본 JSON을 요구하지 않는다.
    return of(orderedSub, idempotencyKey, items, useProfileShippingInfo, recipientName,
        recipientPhoneNumber, recipientAddress, shippingMemo, null);
  }

  public static PrepareOrderLineRequest of(
      String orderedSub,
      String idempotencyKey,
      List<Item> items,
      Boolean useProfileShippingInfo,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo,
      String requestBody) {
    return PrepareOrderLineRequest.builder()
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .items(items)
        .useProfileShippingInfo(useProfileShippingInfo)
        .recipientName(recipientName)
        .recipientPhoneNumber(recipientPhoneNumber)
        .recipientAddress(recipientAddress)
        .shippingMemo(shippingMemo)
        .requestBody(requestBody)
        .build();
  }

  @Getter
  public static final class Item {
    private final String cartItemId;
    private final String targetId;
    private final String targetItemColor;
    private final String targetItemSize;
    private final String targetType;
    private final long quantity;
    private final BigDecimal requestedUnitPrice;

    private Item(
        String targetId,
        String targetType,
        long quantity,
        BigDecimal requestedUnitPrice,
        String cartItemId,
        String targetItemColor,
        String targetItemSize) {
      this.cartItemId = cartItemId == null || cartItemId.isBlank() ? null : cartItemId.trim();
      this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
      this.targetType = OrderContractAssert.normalizeType("targetType", targetType);
      if (!getSupportedSet().contains(this.targetType))
        throw new IllegalArgumentException("지원하지 않는 구매 대상입니다.");
      if (!"PRODUCT".equals(this.targetType) && quantity != 1)
        throw new IllegalArgumentException("디지털 상품은 한 개만 구매할 수 있습니다.");
      this.targetItemColor = ProductInventoryKey.option(targetItemColor);
      this.targetItemSize = ProductInventoryKey.sizeOption(targetItemSize);
      ProductInventoryKey.of(targetId, this.targetItemColor, this.targetItemSize);
      if (!"PRODUCT".equals(this.targetType) && (targetItemColor != null || targetItemSize != null))
        throw new IllegalArgumentException("색상·사이즈는 실물 상품에만 지정할 수 있습니다.");
      this.quantity = OrderContractAssert.requirePositiveQuantity(quantity);
      this.requestedUnitPrice =
          ValidationAssert.requireNonNull("requestedUnitPrice", requestedUnitPrice);
      if (requestedUnitPrice.signum() < 0)
        throw new IllegalArgumentException("requestedUnitPrice must be non-negative");
    }

    public String getInventoryId() {
      return ProductInventoryKey.of(targetId, targetItemColor, targetItemSize);
    }

    public static Item of(
        String targetId,
        String targetType,
        long quantity,
        BigDecimal requestedUnitPrice,
        String cartItemId,
        String targetItemColor,
        String targetItemSize) {
      return new Item(
          targetId,
          targetType,
          quantity,
          requestedUnitPrice,
          cartItemId,
          targetItemColor,
          targetItemSize);
    }

    public static Item of(
        String targetId, String targetType, long quantity, BigDecimal requestedUnitPrice) {
      return new Item(targetId, targetType, quantity, requestedUnitPrice, null, null, null);
    }

    public static Item of(
        String targetId,
        String targetType,
        long quantity,
        BigDecimal requestedUnitPrice,
        String cartItemId) {
      return new Item(targetId, targetType, quantity, requestedUnitPrice, cartItemId, null, null);
    }
  }

  private static Set<String> getSupportedSet(){
    return Set.of("PRODUCT", "EMOJI", "MEME_EMOJI");
  }
}

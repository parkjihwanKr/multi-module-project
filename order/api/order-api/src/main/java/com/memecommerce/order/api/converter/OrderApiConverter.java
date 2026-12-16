package com.memecommerce.order.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.dto.OrderRequestDto.CancelOneDto;
import com.memecommerce.order.api.dto.OrderRequestDto.CreateFromCartDto;
import com.memecommerce.order.api.dto.OrderRequestDto.PrepareDto;
import com.memecommerce.order.api.dto.OrderRequestDto.PrepareLineDto;
import com.memecommerce.order.api.dto.OrderRequestDto.RefundDto;
import com.memecommerce.order.api.support.OrderApiParser;
import com.memecommerce.order.contract.usecase.request.CancelOrderRequest;
import com.memecommerce.order.contract.usecase.request.CreateOrderFromCartRequest;
import com.memecommerce.order.contract.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.contract.usecase.request.GetMyItemOrderPageRequest;
import com.memecommerce.order.contract.usecase.request.GetMyOrderPageRequest;
import com.memecommerce.order.contract.usecase.request.GetOrderRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.contract.usecase.request.RefundOrderRequest;
import com.memecommerce.order.contract.usecase.request.SellerCancelProductOrderRequest;
import java.math.BigDecimal;
import java.util.List;

public final class OrderApiConverter {
  private OrderApiConverter() {}

  public static PrepareOrderRequest toPrepareRequest(
      PrepareDto dto, String sub, String idempotencyKey) {
    BigDecimal price = OrderApiParser.requirePositivePrice(dto.getPrice());

    return PrepareOrderRequest.builder()
        .orderedSub(sub)
        .idempotencyKey(idempotencyKey)
        .targetId(dto.getTargetId())
        .targetType(dto.getTargetType())
        .targetItemColor(dto.getTargetItemColor())
        .targetItemSize(dto.getTargetItemSize())
        .quantity(dto.getQuantity())
        .requestedUnitPrice(price)
        .overwriteExisting(dto.getOverwriteExisting())
        .useProfileShippingInfo(dto.getUseProfileShippingInfo())
        .recipientName(dto.getRecipientName())
        .recipientPhoneNumber(dto.getRecipientPhoneNumber())
        .recipientAddress(dto.getRecipientAddress())
        .shippingMemo(dto.getShippingMemo())
        .build();
  }

  public static PrepareLineDto toBurstPrepareLineDto(
      OrderRequestDto.BurstPrepareProductDto dto) {
    if (dto.getTargetType() != null && !"PRODUCT".equals(dto.getTargetType()))
      throw new IllegalArgumentException("타임세일은 PRODUCT만 주문할 수 있습니다.");
    return PrepareLineDto.builder().items(List.of(
        OrderRequestDto.TargetItemDto.builder()
          .targetId(dto.getProductId()).targetType("PRODUCT").unitPrice(dto.getUnitPrice())
          .quantity(dto.getQuantity()).targetItemColor(dto.getTargetItemColor())
          .targetItemSize(dto.getTargetItemSize()).build()))
        .useProfileShippingInfo(dto.getUseProfileShippingInfo()).recipientName(dto.getRecipientName())
        .recipientPhoneNumber(dto.getRecipientPhoneNumber()).recipientAddress(dto.getRecipientAddress())
        .shippingMemo(dto.getShippingMemo()).build();
  }

  public static PrepareLineDto toBurstPrepareEmojiItemLineDto(
      OrderRequestDto.BurstPrepareEmojiItemDto dto) {
    if (!java.util.Set.of("EMOJI", "MEME_EMOJI").contains(
        dto.getTargetType() == null ? "" : dto.getTargetType()))
      throw new IllegalArgumentException("EMOJI 또는 MEME_EMOJI만 주문할 수 있습니다.");
    if (dto.getQuantity() == null || dto.getQuantity() != 1L)
      throw new IllegalArgumentException("이모지 아이템 수량은 1개여야 합니다.");
    return PrepareLineDto.builder().items(java.util.List.of(
        OrderRequestDto.TargetItemDto.builder().targetId(dto.getEmojiItemId())
            .targetType(dto.getTargetType()).unitPrice(dto.getUnitPrice()).quantity(1L).build()))
        .useProfileShippingInfo(false).recipientName(dto.getRecipientName())
        .recipientPhoneNumber(dto.getRecipientPhoneNumber()).recipientAddress(dto.getRecipientAddress())
        .shippingMemo(dto.getShippingMemo()).build();
  }

  public static PrepareOrderLineRequest toPrepareLineRequest(
      PrepareLineDto dto, String sub, String idempotencyKey) {
    return toPrepareLineRequest(dto, sub, idempotencyKey, null);
  }

  public static PrepareOrderLineRequest toPrepareLineRequest(
      PrepareLineDto dto, String sub, String idempotencyKey, String requestBody) {
    return PrepareOrderLineRequest.of(
        sub,
        idempotencyKey,
        dto.getItems().stream()
            .map(
                item ->
                    PrepareOrderLineRequest.Item.of(
                        item.getTargetId(),
                        item.getTargetType(),
                        item.getQuantity(),
                        OrderApiParser.requirePositivePrice(item.getUnitPrice()),
                        item.getCartItemId(),
                        item.getTargetItemColor(),
                        item.getTargetItemSize()))
            .toList(),
        dto.getUseProfileShippingInfo(),
        dto.getRecipientName(),
        dto.getRecipientPhoneNumber(),
        dto.getRecipientAddress(),
        dto.getShippingMemo(),
        requestBody);
  }

  public static CreateOrderFromCartRequest toCreateFromCartRequest(
      CreateFromCartDto dto, String sub, String idempotencyKey) {
    return CreateOrderFromCartRequest.of(
        sub,
        idempotencyKey,
        dto.getCartItemIds(),
        dto.getUseProfileShippingInfo(),
        dto.getRecipientName(),
        dto.getRecipientPhoneNumber(),
        dto.getRecipientAddress(),
        dto.getShippingMemo());
  }

  public static CancelOrderRequest toCancelRequest(
      CancelOneDto dto, String orderId, String orderedSub) {
    return CancelOrderRequest.of(
        orderedSub,
        orderId,
        dto.getTargetType(),
        dto.getTargetId(),
        dto.getIdempotencyKey(),
        dto.getReason(),
        dto.getReasonCode());
  }

  public static SellerCancelProductOrderRequest toSellerCancelProductOrderRequest(
      OrderRequestDto.SellerCancelProductDto dto, String orderId, String sellerSub, String role) {
    return SellerCancelProductOrderRequest.of(
        sellerSub, role, orderId, dto.getIdempotencyKey(), dto.getReason(), dto.getReasonCode());
  }

  public static GetMyOrderPageRequest toGetMyOrderPageRequest(
      String sub, String status, String type, PageRequest pageRequest) {
    return GetMyOrderPageRequest.of(sub, status, type, pageRequest);
  }

  public static GetMyItemOrderPageRequest toGetMyItemOrderPageRequest(
      String sub, String status, String type, PageRequest pageRequest) {
    return GetMyItemOrderPageRequest.of(sub, status, type, pageRequest);
  }

  public static RefundOrderRequest toRefundOrderCommand(RefundDto dto, String orderId, String sub) {
    return RefundOrderRequest.of(
        sub,
        orderId,
        dto.getTargetType(),
        dto.getTargetId(),
        dto.getIdempotencyKey(),
        dto.getPaymentKey(),
        dto.getReasonCode());
  }

  public static DeleteRestoreOrderRequest toDeleteRestoreRequest(
      String id, String sub, boolean flag) {
    return DeleteRestoreOrderRequest.of(id, sub, flag);
  }

  public static GetOrderRequest toGetRequest(String id, String sub) {
    return GetOrderRequest.of(id, sub);
  }
}

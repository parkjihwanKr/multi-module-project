package com.memecommerce.order.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.api.dto.OrderRequestDto.CancelOneDto;
import com.memecommerce.order.api.dto.OrderRequestDto.CreateFromCartDto;
import com.memecommerce.order.api.dto.OrderRequestDto.PatchOneDto;
import com.memecommerce.order.api.dto.OrderRequestDto.PrepareDto;
import com.memecommerce.order.api.dto.OrderRequestDto.RefundDto;
import com.memecommerce.order.api.support.OrderApiParser;
import com.memecommerce.order.contract.usecase.request.CancelOrderRequest;
import com.memecommerce.order.contract.usecase.request.CreateOrderFromCartRequest;
import com.memecommerce.order.contract.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.contract.usecase.request.GetMyItemOrderPageRequest;
import com.memecommerce.order.contract.usecase.request.GetMyOrderPageRequest;
import com.memecommerce.order.contract.usecase.request.GetOrderRequest;
import com.memecommerce.order.contract.usecase.request.PatchOrderRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.contract.usecase.request.RefundOrderRequest;
import java.math.BigDecimal;

public final class OrderApiConverter {
  private OrderApiConverter() {}

  public static PrepareOrderRequest toPrepareRequest(
      PrepareDto dto, String sub, String idempotencyKey) {
    BigDecimal price = OrderApiParser.requirePositivePrice(dto.getPrice());
    BigDecimal totalPrice = price.multiply(BigDecimal.valueOf(dto.getQuantity()));

    return PrepareOrderRequest.of(
        sub,
        idempotencyKey,
        dto.getTargetId(),
        dto.getTargetType(),
        dto.getQuantity(),
        totalPrice,
        dto.getOverwriteExisting(),
        dto.getUseProfileShippingInfo(),
        dto.getRecipientName(),
        dto.getRecipientPhoneNumber(),
        dto.getRecipientAddress(),
        dto.getShippingMemo());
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

  public static PatchOrderRequest toPatchRequest(String sub, String orderId, PatchOneDto dto) {
    return PatchOrderRequest.of(
        orderId,
        sub,
        dto.getTargetType(),
        dto.getTargetId(),
        dto.getQuantity(),
        dto.getIdempotencyKey(),
        dto.getPaymentKey(),
        dto.getPaymentProvider(),
        dto.getPaymentMethod(),
        toOptionalPositiveAmount(dto.getAmount()),
        dto.getCurrency());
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

  public static GetMyOrderPageRequest toGetMyOrderPageRequest(
      String sub, String status, PageRequest pageRequest) {
    return GetMyOrderPageRequest.of(sub, status, pageRequest);
  }

  public static GetMyOrderPageRequest toGetMyOrderPageRequest(
      String sub, String status, String type, PageRequest pageRequest) {
    return GetMyOrderPageRequest.of(sub, status, type, pageRequest);
  }

  public static GetMyItemOrderPageRequest toGetMyProductOrderPageCommand(
      String sub, String status, PageRequest pageRequest) {
    return GetMyItemOrderPageRequest.of(sub, status, pageRequest);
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

  private static BigDecimal toOptionalPositiveAmount(Long amount) {
    if (amount == null) {
      return null;
    }

    if (amount <= 0) {
      throw new IllegalArgumentException("amount??0蹂대떎 而ㅼ빞 ?⑸땲??");
    }

    return BigDecimal.valueOf(amount);
  }
}

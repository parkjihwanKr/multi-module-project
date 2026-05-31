package com.memecommerce.order.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.order.api.dto.OrderRequestDto.CancelOneDto;
import com.memecommerce.order.api.dto.OrderRequestDto.PatchOneDto;
import com.memecommerce.order.api.dto.OrderRequestDto.PrepareDto;
import com.memecommerce.order.api.dto.OrderRequestDto.RefundDto;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.general.request.GetMyOrderPageRequest;
import com.memecommerce.order.port.usecase.general.request.GetMyProductOrderPageRequest;
import com.memecommerce.order.port.usecase.general.request.PatchOrderRequest;
import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import java.math.BigDecimal;

public class OrderApiConverter {
  private OrderApiConverter() {}

  public static PrepareOrderRequest toPrepareRequest(
      PrepareDto dto, String sub, String idempotencyKey) {
    BigDecimal totalPrice =
        BigDecimal.valueOf(dto.getPrice()).multiply(BigDecimal.valueOf(dto.getQuantity()));

    return PrepareOrderRequest.of(
        sub,
        idempotencyKey,
        dto.getProductId(),
        dto.getQuantity(),
        totalPrice,
        dto.getOverwriteExisting(),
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
        dto.getProductId(),
        dto.getQuantity(),
        dto.getIdempotencyKey(),
        dto.getPaymentKey(),
        dto.getPaymentProvider(),
        dto.getPaymentMethod(),
        dto.getAmount(),
        dto.getCurrency());
  }

  public static CancelOrderRequest toCancelRequest(
      CancelOneDto dto, String orderId, String orderedSub) {
    return CancelOrderRequest.of(
        orderedSub,
        orderId,
        dto.getProductId(),
        dto.getIdempotencyKey(),
        dto.getReason(),
        dto.getReasonCode());
  }

  public static GetMyOrderPageRequest toGetMyOrderPageRequest(
      String sub, String status, PageRequest<G> pageRequest) {
    return GetMyOrderPageRequest.of(sub, status, pageRequest);
  }

  public static GetMyProductOrderPageRequest toGetMyProductOrderPageCommand(
      String sub, String status, PageRequest<G> pageRequest) {
    return GetMyProductOrderPageRequest.of(sub, status, pageRequest);
  }

  public static RefundOrderRequest toRefundOrderCommand(RefundDto dto, String orderId, String sub) {
    return RefundOrderRequest.of(
        sub,
        orderId,
        dto.getProductId(),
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

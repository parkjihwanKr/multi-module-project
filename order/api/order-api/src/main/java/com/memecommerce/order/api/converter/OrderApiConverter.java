package com.memecommerce.order.api.converter;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.dto.OrderRequestDto.CancelOneDto;
import com.memecommerce.order.api.dto.OrderRequestDto.PrepareDto;
import com.memecommerce.order.api.dto.OrderRequestDto.RefundDto;
import com.memecommerce.order.api.dto.OrderRequestDto.UpdateOneDto;
import com.memecommerce.order.api.view.OrderView;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.general.command.GetMyOrderPageCommand;
import com.memecommerce.order.port.usecase.general.request.GetMyProductOrderPageRequest;
import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.general.request.UpdateOrderRequest;
import com.memecommerce.order.port.usecase.general.request.CheckoutOrderRequest;
import com.memecommerce.order.port.usecase.general.result.GetMyOrderResult;
import com.memecommerce.order.port.usecase.general.result.GetMyProductOrderResult;
import com.memecommerce.order.port.usecase.general.response.UpdateOrderResponse;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class OrderApiConverter {
  private OrderApiConverter(){}

  public static PrepareOrderRequest toPrepareCommand(PrepareDto dto, String orderedSub){
    return PrepareOrderRequest.builder()
        .quantity(dto.getQuantity())
        .recipientAddress(dto.getRecipientAddress())
        .recipientName(dto.getRecipientName())
        .recipientPhoneNumber(dto.getRecipientPhoneNumber())
        .overwriteExisting(dto.getOverwriteExisting())
        .productId(dto.getProductId())
        .shippingMemo(dto.getShippingMemo())
        .useProfileShippingInfo(dto.getUseProfileShippingInfo())
        .orderedSub(orderedSub)
        .build();
  }

  public static CheckoutOrderRequest toCheckoutRequest(
      OrderRequestDto.CheckoutDto dto, String sub, String idempotencyKey){
    BigDecimal totalPrice = BigDecimal.valueOf(dto.getPrice())
        .multiply(BigDecimal.valueOf(dto.getQuantity()));

    return CheckoutOrderRequest.builder()
        .quantity(dto.getQuantity())
        .totalPrice(totalPrice)
        .idempotencyKey(idempotencyKey)
        .recipientAddress(dto.getRecipientAddress())
        .recipientName(dto.getRecipientName())
        .recipientPhoneNumber(dto.getRecipientPhoneNumber())
        .overwriteExisting(dto.getOverwriteExisting())
        .productId(dto.getProductId())
        .shippingMemo(dto.getShippingMemo())
        .useProfileShippingInfo(dto.getUseProfileShippingInfo())
        .orderedSub(sub)
        .build();
  }

//  public static CreateOrderCommand toCreateCommand(CreateOneDto dto, String orderedSub){
//    return CreateOrderCommand.builder()
//        .id(dto.getOrderId())
//        .orderedSub(orderedSub)
//        .idempotencyKey(dto.getIdempotencyKey())
//        .paymentMethod(dto.getPaymentMethod())
//        .paymentProvider(dto.getPaymentProvider())
//        .amount(dto.getAmount())
//        .currency(dto.getCurrency())
//        .quantity(dto.getQuantity())
//        .build();
//  }

  public static UpdateOrderRequest toUpdateCommand(String sub, String orderId, UpdateOneDto dto){
    return UpdateOrderRequest.builder()
        .id(orderId)
        .orderedSub(sub)
        .idempotencyKey(dto.getIdempotencyKey())
        .paymentMethod(dto.getPaymentMethod())
        .paymentProvider(dto.getPaymentProvider())
        .amount(dto.getAmount())
        .currency(dto.getCurrency())
        .quantity(dto.getQuantity())
        .build();
  }

  public static CancelOrderRequest toCancelRequest(
      CancelOneDto dto, String orderId, String orderedSub){
    return CancelOrderRequest.builder()
        .id(orderId)
        .productId(dto.getProductId())
        .amount(dto.getAmount())
        .paymentKey(dto.getPaymentKey())
        .idempotencyKey(dto.getIdempotencyKey())
        .orderedSub(orderedSub)
        .reasonCode(dto.getReasonCode())
        .reason(dto.getReason())
        .build();
  }

  public static PageResult<OrderView> toMyPageView(PageResult<GetMyOrderResult> currentPage) {
    if (currentPage == null || currentPage.getItems() == null) {
      return PageResult.of(Collections.emptyList(), null);
    }

    List<OrderView> items = currentPage.getItems().stream()
        .map(OrderApiConverter::fromMyPageOrder)
        .collect(Collectors.toList());

    return PageResult.of(items, currentPage.getNextCursor());
  }

  public static PageResult<OrderView> toMyProductPageView(
      PageResult<GetMyProductOrderResult> currentPage) {
    if (currentPage == null || currentPage.getItems() == null) {
      return PageResult.of(Collections.emptyList(), null);
    }

    List<OrderView> items = currentPage.getItems().stream()
        .map(OrderApiConverter::fromMyProductPageOrder)
        .collect(Collectors.toList());

    return PageResult.of(items, currentPage.getNextCursor());
  }

  private static OrderView fromMyPageOrder(GetMyOrderResult getMyOrderResult) {
    if (getMyOrderResult == null) return null;

    return OrderView.builder()
        .id(getMyOrderResult.getId())
        .productId(getMyOrderResult.getProductId())
        .quantity(getMyOrderResult.getQuantity())
        // TODO : 여기 sub로 바꿔놨는데, 이후에 확인해봐야함.
//        .productOwnerNickname(getMyOrderResult.getProductOwnerSub())
//        .orderedNickname(getMyOrderResult.getOrderedSub())
//        .orderStatus(getMyOrderResult.getStatus() != null ? order.getStatus().name() : null)
        .totalPrice(getMyOrderResult.getTotalPrice())
        // .createdAt(getMyOrderResult.getCreatedAt())
        // .paidAt(getMyOrderResult.getPaidAt())
        // .cancelledAt(getMyOrderResult.getCancelledAt())
        .cancelReason(getMyOrderResult.getCancelReason().toString())
        .paymentProvider(getMyOrderResult.getPaymentProvider())
        .paymentMethod(getMyOrderResult.getPaymentMethod())
        .build();
  }

  private static OrderView fromMyProductPageOrder(GetMyProductOrderResult getMyOrderResult) {
    if (getMyOrderResult == null) return null;

    return OrderView.builder()
//        .id(getMyOrderResult.getId())
//        .productId(getMyOrderResult.getProductId())
//        .quantity(getMyOrderResult.getQuantity())
//        // TODO : 여기 sub로 바꿔놨는데, 이후에 확인해봐야함.
////        .productOwnerNickname(getMyOrderResult.getProductOwnerSub())
////        .orderedNickname(getMyOrderResult.getOrderedSub())
////        .orderStatus(getMyOrderResult.getStatus() != null ? order.getStatus().name() : null)
//        .totalPrice(getMyOrderResult.getTotalPrice())
//        // .createdAt(getMyOrderResult.getCreatedAt())
//        // .paidAt(getMyOrderResult.getPaidAt())
//        // .cancelledAt(getMyOrderResult.getCancelledAt())
//        .cancelReason(getMyOrderResult.getCancelReason().toString())
//        .paymentProvider(getMyOrderResult.getPaymentProvider())
//        .paymentMethod(getMyOrderResult.getPaymentMethod())
        .build();
  }

  public static GetMyOrderPageCommand toGetMyOrderPageCommand(
      String sub, String status, PageRequest pageRequest){
    return GetMyOrderPageCommand.builder()
        .sub(sub)
        .status(status)
        .pageRequest(pageRequest)
        .build();
  }

  public static GetMyProductOrderPageRequest toGetMyProductOrderPageCommand(
      String sub, String status, PageRequest pageRequest){
    return GetMyProductOrderPageRequest.builder()
        .sub(sub)
        .status(status)
        .pageRequest(pageRequest)
        .build();
  }

  public static OrderView toDetailView(Order order){
    return OrderView.builder()
        .id(order.getId())
        .productId(order.getProductId())
        .productName(order.getProductName())
        .productDescription(order.getProductDescription())
        .productOwnerNickname(order.getProductOwnerNickname())
        .build();
  }

  public static OrderView toUpdateView(UpdateOrderResponse orderResult){
    return OrderView.builder()
        .id(orderResult.getOrderId())
        .productId(orderResult.getProductId())
//        .productName(orderResult.getProductName())
//        .productDescription(orderResult.getDescription())
//        .productOwnerNickname(orderResult.getProductOwnerNickname())
        .build();
  }

  public static RefundOrderRequest toRefundOrderCommand(
      RefundDto dto, String orderId, String sub){
    return RefundOrderRequest.builder()
        .sub(sub)
        .orderId(orderId)
        .productId(dto.getProductId())
        .idempotencyKey(dto.getIdempotencyKey())
        .paymentKey(dto.getPaymentKey())
        .reasonCode(dto.getReasonCode())
        .build();
  }

  public static DeleteRestoreOrderRequest toDeleteRestoreRequest(
      String id, String sub, boolean flag){
    return DeleteRestoreOrderRequest.of(id, sub, flag);
  }

  public static GetOrderRequest toGetRequest(String id, String sub){
    return GetOrderRequest.of(id, sub);
  }
}

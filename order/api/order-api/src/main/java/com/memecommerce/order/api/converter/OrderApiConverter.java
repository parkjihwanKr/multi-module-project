package com.memecommerce.order.api.converter;

import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.api.dto.OrderRequestDto.CancelOneDto;
import com.memecommerce.order.api.dto.OrderRequestDto.CreateOneDto;
import com.memecommerce.order.api.dto.OrderRequestDto.PrepareDto;
import com.memecommerce.order.app.usecase.command.CancelOrderCommand;
import com.memecommerce.order.app.usecase.command.CreateOrderCommand;
import com.memecommerce.order.app.usecase.command.PrepareOrderCommand;
import com.memecommerce.order.domain.spec.OrderSpec;
import com.memecommerce.product.port.snapshot.ProductSnapshot;

public class OrderApiConverter {
  private OrderApiConverter(){}

  public static OrderSpec.Prepare toPrepareSpec(
      OrderRequestDto.PrepareDto dto, String orderedSub, ProductSnapshot orderedProduct) {
    return OrderSpec.Prepare.builder()
        .productId(dto.getProductId())
        .price(orderedProduct.getPrice())
        .quantity(dto.getQuantity())
        .productStatus(orderedProduct.getStatus())
        .orderedSub(orderedSub)
        .productOwnerSub(orderedProduct.getOwnerSub())
        .useProfileShippingInfo(dto.getUseProfileShippingInfo())
        .recipientName(dto.getRecipientName())
        .recipientPhoneNumber(dto.getRecipientPhoneNumber())
        .recipientAddress(dto.getRecipientAddress())
        .shippingMemo(dto.getShippingMemo())
        .build();
  }

  public static OrderSpec.Create toCreateSpec(
      OrderRequestDto.CreateOneDto dto,
      String orderedSub, ProductSnapshot orderedProduct){
    return OrderSpec.Create.builder()
        .id(dto.getOrderId())
        .productId(dto.getProductId())
        .price(orderedProduct.getPrice())
        .quantity(dto.getQuantity())
        .productStatus(orderedProduct.getStatus())
        .idempotencyKey(dto.getIdempotencyKey())
        .orderedSub(orderedSub)
        .paymentKey(dto.getPaymentKey())
        .paymentMethod(dto.getPaymentMethod())
        .paymentProvider(dto.getPaymentProvider())
        .build();
  }

  public static PrepareOrderCommand toPrepareCommand(PrepareDto dto, String orderedSub){
    return PrepareOrderCommand.builder()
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

  public static CreateOrderCommand toCreateCommand(CreateOneDto dto, String orderedSub){
    return CreateOrderCommand.builder().build();
  }

  public static CancelOrderCommand toCancelCommand(CancelOneDto dto, String orderedSub){
    return CancelOrderCommand.builder()
        .id(dto.getOrderId())
        .productId(dto.getProductId())
        //.price(orderedProduct.getPrice())
        .quantity(dto.getQuantity())
        .idempotencyKey(dto.getIdempotencyKey())
        //.productStatus(orderedProduct.getStatus())
        .orderedSub(orderedSub)
        .reason(dto.getReason())
        .build();
  }
}

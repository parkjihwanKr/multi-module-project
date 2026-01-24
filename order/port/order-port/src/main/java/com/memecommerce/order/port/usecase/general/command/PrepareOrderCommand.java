package com.memecommerce.order.port.usecase.general.command;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PrepareOrderCommand {
  private final String orderedSub;
  private final String productId;
  private final long quantity;
  private final BigDecimal totalPrice;
  private final boolean overwriteExisting;
  private final Boolean useProfileShippingInfo;
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;

//  public static OrderSpec.Prepare toPrepareSpec(
//      PrepareOrderCommand command, ProductSnapshot productSnapshot) {
//    return OrderSpec.Prepare.builder()
//        .productId(productSnapshot.getId())
//        .price(productSnapshot.getPrice())
//        .quantity(command.getQuantity())
//        .totalPrice(command.getTotalPrice())
//        .productStatus(productSnapshot.getStatus())
//        .orderedSub(command.getOrderedSub())
//        .productOwnerSub(productSnapshot.getOwnerSub())
//        .overwriteExisting(command.isOverwriteExisting())
//        .useProfileShippingInfo(command.getUseProfileShippingInfo())
//        .recipientName(command.getRecipientName())
//        .recipientPhoneNumber(command.getRecipientPhoneNumber())
//        .recipientAddress(command.getRecipientAddress())
//        .shippingMemo(command.getShippingMemo())
//        .build();
//  }
}

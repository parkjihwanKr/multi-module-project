package com.memecommerce.order.app.usecase.command;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.spec.OrderSpec;
import com.memecommerce.order.port.usecase.command.PrepareTxnCommand;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import java.math.BigDecimal;
import java.time.Duration;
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

  public static OrderSpec.Prepare toPrepareSpec(
      PrepareOrderCommand command, ProductSnapshot productSnapshot) {
    return OrderSpec.Prepare.builder()
        .productId(productSnapshot.getId())
        .price(productSnapshot.getPrice())
        .quantity(command.getQuantity())
        .totalPrice(command.getTotalPrice())
        .productStatus(productSnapshot.getStatus())
        .orderedSub(command.getOrderedSub())
        .productOwnerSub(productSnapshot.getOwnerSub())
        .overwriteExisting(command.isOverwriteExisting())
        .useProfileShippingInfo(command.getUseProfileShippingInfo())
        .recipientName(command.getRecipientName())
        .recipientPhoneNumber(command.getRecipientPhoneNumber())
        .recipientAddress(command.getRecipientAddress())
        .shippingMemo(command.getShippingMemo())
        .build();
  }

  public static PrepareTxnCommand toPrepareTxnCommandNotOverwrite(Order existOrder) {
    return PrepareTxnCommand.builder()
        .orderId(existOrder.getId())
        .productId(existOrder.getProductId())
        // 재초기화
        .holdTtl(Duration.ofMinutes(15L))
        .idempotencyKey(existOrder.getIdempotencyKey())
        .orderedSub(existOrder.getOrderedSub())
        .quantity(existOrder.getQuantity())
        .build();
  }

  // TTL 15분
  public static PrepareTxnCommand toPrepareTxnCommand(
      String orderId, String idempotencyKey, PrepareOrderCommand command, String productId) {
    return PrepareTxnCommand.builder()
        .orderId(orderId)
        .productId(productId)
        .holdTtl(Duration.ofMinutes(15L))
        .idempotencyKey(idempotencyKey)
        .orderedSub(command.getOrderedSub())
        .quantity(command.getQuantity())
        .useProfileShippingInfo(command.getUseProfileShippingInfo())
        .recipientName(command.getRecipientName())
        .recipientPhoneNumber(command.getRecipientPhoneNumber())
        .recipientAddress(command.getRecipientAddress())
        .shippingMemo(command.getShippingMemo())
        .build();
  }
}

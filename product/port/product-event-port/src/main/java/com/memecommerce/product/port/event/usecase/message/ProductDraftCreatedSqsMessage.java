package com.memecommerce.product.port.event.usecase.message;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.product.contract.event.ProductDraftCreatedQueueMessage;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ProductDraftCreatedSqsMessage {
  private final String productId;
  private final String userSub;
  private final String productName;
  private final String ownerNickname;

  @Builder
  private ProductDraftCreatedSqsMessage(
      String productId, String userSub, String productName, String ownerNickname) {
    this.productId = ValidationAssert.requireNonNull("productId", productId);
    this.userSub = userSub;
    this.productName = productName;
    this.ownerNickname = ownerNickname;
  }

  public static List<ProductDraftCreatedSqsMessage> fromList(
      List<ProductDraftCreatedQueueMessage> messages){
    return messages.stream().map(ProductDraftCreatedSqsMessage::from).toList();
  }

  public static ProductDraftCreatedSqsMessage from(ProductDraftCreatedQueueMessage message){
    return ProductDraftCreatedSqsMessage.builder()
        .productId(message.productId())
        .userSub(message.userSub())
        .productName(message.productName())
        .ownerNickname(message.ownerNickname())
        .build();
  }
}

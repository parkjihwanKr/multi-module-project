package com.memecommerce.product.adapters.lambda.event.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.platform.lambda.ddb.DdbStreamInsertMapper;
import com.memecommerce.product.contract.event.PublishProductDraftCreatedToQueueRequest;
import com.memecommerce.product.contract.event.ProductDraftCreatedQueueMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ProductDraftCreatedStreamCommandConverter {
  private static final String REVIEW_PENDING = "REVIEW_PENDING";

  private ProductDraftCreatedStreamCommandConverter() {}

  public static PublishProductDraftCreatedToQueueRequest toCommand(DynamodbEvent event) {
    List<Map<String, AttributeValue>> newImages = DdbStreamInsertMapper.extractInsertNewImages(event);
    if (newImages.isEmpty()) return PublishProductDraftCreatedToQueueRequest.empty();

    List<ProductDraftCreatedQueueMessage> messages = new ArrayList<>();
    for (Map<String, AttributeValue> newImage : newImages) {
      String status = stringValue(newImage.get("status"));
      if (!REVIEW_PENDING.equals(status)) continue;

      String productId = stringValue(newImage.get("id"));
      String userSub = stringValue(newImage.get("userSub"));
      String productName = stringValue(newImage.get("name"));
      String ownerNickname = stringValue(newImage.get("ownerNickname"));

      if (isBlank(productId) || isBlank(userSub) || isBlank(productName) || isBlank(ownerNickname))
        continue;

      messages.add(ProductDraftCreatedQueueMessage.of(
          productId, userSub, productName, ownerNickname));
    }

    return messages.isEmpty()
        ? PublishProductDraftCreatedToQueueRequest.empty()
        : PublishProductDraftCreatedToQueueRequest.of(messages);
  }

  private static String stringValue(AttributeValue attributeValue) {
    if (attributeValue == null || attributeValue.getS() == null) return null;
    return attributeValue.getS();
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}

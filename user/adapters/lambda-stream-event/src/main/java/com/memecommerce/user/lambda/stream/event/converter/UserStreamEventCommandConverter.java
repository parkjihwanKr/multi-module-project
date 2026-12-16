package com.memecommerce.user.lambda.stream.event.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.user.port.stream.event.usecase.command.PublishUserStreamEventToQueueCommand;
import com.memecommerce.user.port.stream.event.usecase.message.UserStreamEventQueueMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class UserStreamEventCommandConverter {

  public static PublishUserStreamEventToQueueCommand toCommand(DynamodbEvent event){
    if (event == null || event.getRecords() == null) {
      return PublishUserStreamEventToQueueCommand.empty();
    }
    List<UserStreamEventQueueMessage> messages = new ArrayList<>();
    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      if (record == null || !"INSERT".equals(record.getEventName()) || record.getDynamodb() == null) {
        continue;
      }
      Map<String, AttributeValue> image = record.getDynamodb().getNewImage();
      String eventType = text(image, "eventType");
      if (!"TOUCH_LOGIN".equals(eventType)
          && !"PATCH_NICKNAME".equals(eventType)
          && !"SOFT_DELETE".equals(eventType)) {
        continue;
      }
      String outboxId = text(image, "outboxId");
      String userId = text(image, "userId");
      String userSub = text(image, "userSub");
      if (blank(outboxId) || blank(userId) || blank(userSub)) {
        continue;
      }
      messages.add(UserStreamEventQueueMessage.of(
          eventType,
          outboxId,
          userId,
          userSub,
          text(image, "pubId"),
          text(image, "ownerNickname")));
    }
    return PublishUserStreamEventToQueueCommand.of(messages);
  }

  private static String text(Map<String, AttributeValue> image, String field) {
    AttributeValue value = image == null ? null : image.get(field);
    return value == null ? null : value.getS();
  }

  private static boolean blank(String value) {
    return value == null || value.isBlank();
  }
}

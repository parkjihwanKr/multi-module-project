package com.memecommerce.comment.adapters.lambda.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.platform.lambda.ddb.DdbAttr;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class CommentHardDeleteReactionCleanupStreamConverter {
  private CommentHardDeleteReactionCleanupStreamConverter() {}

  public static List<String> extractDeletedCommentIds(DynamodbEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return Collections.emptyList();
    }

    List<String> commentIds = new ArrayList<>();
    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      if (!isRemove(record)) {
        continue;
      }

      Map<String, AttributeValue> oldImage = record.getDynamodb().getOldImage();
      String id = DdbAttr.s(oldImage, "id");
      if (id == null || id.isBlank()) {
        continue;
      }

      commentIds.add(id);
    }
    return commentIds;
  }

  private static boolean isRemove(DynamodbEvent.DynamodbStreamRecord record) {
    return record != null
        && "REMOVE".equals(record.getEventName())
        && record.getDynamodb() != null
        && record.getDynamodb().getOldImage() != null;
  }
}

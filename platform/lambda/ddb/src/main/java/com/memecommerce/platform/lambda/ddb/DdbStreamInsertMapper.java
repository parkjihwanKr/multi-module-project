package com.memecommerce.platform.lambda.ddb;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 
 * 
 */
public final class DdbStreamInsertMapper {
  private DdbStreamInsertMapper() {}

  public static List<Map<String, AttributeValue>> extractInsertNewImages(DynamodbEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty())
      return Collections.emptyList();

    List<Map<String, AttributeValue>> out = new ArrayList<>();
    for (DynamodbEvent.DynamodbStreamRecord r : event.getRecords()) {
      if (r == null || r.getEventName() == null) continue;
      if (!"INSERT".equals(r.getEventName())) continue;

      if (r.getDynamodb() == null || r.getDynamodb().getNewImage() == null) continue;
      out.add(r.getDynamodb().getNewImage());
    }
    return out;
  }
}

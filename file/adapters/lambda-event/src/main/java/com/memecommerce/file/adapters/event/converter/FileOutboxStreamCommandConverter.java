package com.memecommerce.file.adapters.event.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.file.contract.request.FileOutboxStreamRecord;
import com.memecommerce.file.contract.request.PublishFileOutboxToQueueRequest;
import com.memecommerce.platform.lambda.ddb.DdbAttr;
import com.memecommerce.platform.lambda.ddb.DdbStreamInsertMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FileOutboxStreamCommandConverter {
  private FileOutboxStreamCommandConverter() {}

  public static PublishFileOutboxToQueueRequest toCommand(DynamodbEvent event) {
    List<Map<String, AttributeValue>> images = DdbStreamInsertMapper.extractInsertNewImages(event);

    List<FileOutboxStreamRecord> out = new ArrayList<>();
    for (Map<String, AttributeValue> img : images) {
      if (img == null || img.isEmpty()) continue;

      String id = DdbAttr.s(img, "id");
      if (id == null || id.isBlank()) continue;

      String userSub = DdbAttr.s(img, "userSub");
      List<String> pkList = DdbAttr.ss(img, "pkList");
      List<String> skList = DdbAttr.ss(img, "skList");
      Long attempts = DdbAttr.nLong(img, "attempts");
      Long createdAt = DdbAttr.nLong(img, "createdAt");
      String workflowPayload = DdbAttr.s(img, "workflowPayload");
      List<String> expectedObjectKeys = DdbAttr.ss(img, "expectedObjectKeys");

      Map<String, Object> payload = new HashMap<>();
      payload.put("userSub", userSub);
      payload.put("pkList", pkList);
      payload.put("skList", skList);
      payload.put("attempts", attempts);
      payload.put("workflowPayload", workflowPayload);
      payload.put("expectedObjectKeys", expectedObjectKeys);

      String fileId = id;
      String type = DdbAttr.s(img, "eventType");
      if (type == null || type.isBlank()) type = "FILE_CLEANUP_REQUESTED";
      String status = DdbAttr.s(img, "status");

      out.add(new FileOutboxStreamRecord(id, fileId, type, status, payload, createdAt));
    }

    return new PublishFileOutboxToQueueRequest(out);
  }
}

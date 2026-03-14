package com.memecommerce.platform.adapters.lambda.file.converter;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.file.port.usecase.command.FileOutboxStreamRecord;
import com.memecommerce.file.port.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.platform.adapters.lambda.ddb.DdbAttr;
import com.memecommerce.platform.adapters.lambda.ddb.DdbStreamInsertMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FileOutboxStreamCommandConverter {
  private FileOutboxStreamCommandConverter() {}

  public static PublishFileOutboxToQueueCommand toCommand(DynamodbEvent event) {
    List<Map<String, AttributeValue>> images = DdbStreamInsertMapper.extractInsertNewImages(event);

    List<FileOutboxStreamRecord> out = new ArrayList<>();
    for (Map<String, AttributeValue> img : images) {
      if (img == null || img.isEmpty()) continue;

      String id = DdbAttr.s(img, "id");
      if (id == null || id.isBlank()) continue;

      // file-cleanup outbox에서 필요한 값들
      String userSub = DdbAttr.s(img, "userSub");
      List<String> pkList = DdbAttr.ss(img, "pkList");
      List<String> skList = DdbAttr.ss(img, "skList");
      Long attempts = DdbAttr.nLong(img, "attempts");
      Long createdAt = DdbAttr.nLong(img, "createdAt");

      Map<String, Object> payload = new HashMap<>();
      payload.put("userSub", userSub);
      payload.put("pkList", pkList);
      payload.put("skList", skList);
      payload.put("attempts", attempts);

      String fileId = id;
      String type = "FILE_CLEANUP";
      String status = DdbAttr.s(img, "status");

      out.add(new FileOutboxStreamRecord(id, fileId, type, status, payload, createdAt));
    }

    return new PublishFileOutboxToQueueCommand(out);
  }
}

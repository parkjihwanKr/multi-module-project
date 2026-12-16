package com.memecommerce.settlement.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.StreamsEventResponse;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.settlement.contract.app.CaptureOrderSettlementApplicationServiceV1;
import com.memecommerce.settlement.contract.usecase.request.CaptureOrderSettlementRequest;
import com.memecommerce.settlement.wiring.SettlementWiring;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Map;

public final class CaptureOrderSettlementStreamHandler
    implements RequestHandler<DynamodbEvent, StreamsEventResponse> {
  private final CaptureOrderSettlementApplicationServiceV1 service = SettlementWiring.applicationServices().captureOrder();

  @Override
  public StreamsEventResponse handleRequest(DynamodbEvent event, Context context) {
    var failures = new ArrayList<StreamsEventResponse.BatchItemFailure>();
    for (var record : event.getRecords()) {
      var stream = record.getDynamodb();
      try {
        if (stream != null && stream.getNewImage() != null) capture(stream.getNewImage());
      } catch (RuntimeException failure) {
        context.getLogger().log("Settlement order stream failed: " + failure.getClass().getSimpleName());
        failures.add(new StreamsEventResponse.BatchItemFailure(stream.getSequenceNumber()));
      }
    }
    return new StreamsEventResponse(failures);
  }

  private void capture(Map<String, AttributeValue> order) {
    String id = string(order, "id");
    if (id == null || id.startsWith("ORDER_HISTORY_SUMMARY#")
        || !order.containsKey("createdAt")) return;
    String type = string(order, "orderType");
    if (!"PRODUCT".equals(type) && !"ORDER".equals(type)) return;
    Instant orderedAt = Instant.ofEpochMilli(Long.parseLong(order.get("createdAt").getN()));
    Instant confirmedAt = "CONFIRMED".equals(string(order, "status"))
        ? Instant.ofEpochMilli(Long.parseLong(order.get("updatedAt").getN())) : null;
    AttributeValue lines = order.get("lines");
    if (lines == null || lines.getL() == null || lines.getL().isEmpty()) {
      captureLine(id, "0", order, orderedAt, confirmedAt);
      return;
    }
    for (int i = 0; i < lines.getL().size(); i++) {
      var line = lines.getL().get(i).getM();
      if ("PRODUCT".equals(string(line, "targetType")))
        captureLine(id, Integer.toString(i), line, orderedAt, confirmedAt);
    }
  }

  private void captureLine(String orderId, String lineId, Map<String, AttributeValue> line,
      Instant orderedAt, Instant confirmedAt) {
    String seller = string(line, "itemOwnerSub");
    String product = string(line, "targetId");
    if (seller == null || product == null || !line.containsKey("totalPrice")) return;
    service.execute(new CaptureOrderSettlementRequest(orderId, lineId, seller, product, orderedAt,
        new BigDecimal(line.get("totalPrice").getN()), confirmedAt));
  }

  private static String string(Map<String, AttributeValue> item, String field) {
    AttributeValue value = item.get(field);
    return value == null ? null : value.getS();
  }
}

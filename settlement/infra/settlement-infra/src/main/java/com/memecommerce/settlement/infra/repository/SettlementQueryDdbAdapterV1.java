package com.memecommerce.settlement.infra.repository;

import static com.memecommerce.settlement.infra.mapper.SettlementDdbItemMapper.key;
import static com.memecommerce.settlement.infra.mapper.SettlementDdbItemMapper.monthKey;
import static software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS;

import com.memecommerce.settlement.infra.mapper.SettlementDdbItemMapper;
import com.memecommerce.settlement.port.service.SettlementLedgerServiceV1.Page;
import java.time.YearMonth;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class SettlementQueryDdbAdapterV1 {
  private final DynamoDbClient client;
  private final String table;

  public SettlementQueryDdbAdapterV1(DynamoDbClient client, String table) {
    this.client = client;
    this.table = table;
  }

  public boolean hasAccepted(String sellerId, String version) {
    var accepted = get("SELLER#" + sellerId, "ACCEPTANCE#" + version).get("policyAccepted");
    return accepted != null && Boolean.TRUE.equals(accepted.bool());
  }

  public Page list(String sellerId, YearMonth month, String cursor) {
    String pk = monthKey(sellerId, month);
    var page = client.query(r -> {
      r.tableName(table).keyConditionExpression("pk = :pk AND begins_with(sk, :entry)")
          .expressionAttributeValues(Map.of(":pk", fromS(pk), ":entry", fromS("ENTRY#")))
          .consistentRead(true).limit(30);
      if (cursor != null && cursor.startsWith("ENTRY#")) r.exclusiveStartKey(key(pk, cursor));
    });
    return new Page(page.items().stream().map(SettlementDdbItemMapper::entry).toList(),
        SettlementDdbItemMapper.summary(get(pk, "SUMMARY")),
        page.hasLastEvaluatedKey() ? page.lastEvaluatedKey().get("sk").s() : "");
  }

  public Map<String, AttributeValue> loadSnapshot(String orderId, String lineId) {
    return get("ORDER#" + orderId, "LINE#" + lineId);
  }

  public Map<String, AttributeValue> loadLedgerEntry(String sellerId, YearMonth month, String entryId) {
    return get(monthKey(sellerId, month), entryId);
  }

  private Map<String, AttributeValue> get(String pk, String sk) {
    return client.getItem(r -> r.tableName(table).consistentRead(true).key(key(pk, sk))).item();
  }
}

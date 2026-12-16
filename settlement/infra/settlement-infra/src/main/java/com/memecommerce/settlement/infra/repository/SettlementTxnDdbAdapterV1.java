package com.memecommerce.settlement.infra.repository;

import static com.memecommerce.settlement.infra.mapper.SettlementDdbItemMapper.key;
import static com.memecommerce.settlement.infra.mapper.SettlementDdbItemMapper.monthKey;
import static com.memecommerce.settlement.infra.mapper.SettlementDdbItemMapper.number;
import static software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS;

import com.memecommerce.settlement.domain.entity.SettlementPayoutStatus;
import com.memecommerce.settlement.domain.entity.SettlementPolicyAcceptance;
import com.memecommerce.settlement.domain.entity.SettlementSnapshot;
import com.memecommerce.settlement.infra.mapper.SettlementDdbItemMapper;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public final class SettlementTxnDdbAdapterV1 {
  private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
  private final DynamoDbClient client;
  private final String table;


  public SettlementTxnDdbAdapterV1(DynamoDbClient client, String table) {
    this.client = client;
    this.table = table;
  }

  public void accept(SettlementPolicyAcceptance acceptance) {
    var item = new HashMap<>(key("SELLER#" + acceptance.sellerId(), "ACCEPTANCE#" + acceptance.policyVersion()));
    item.put("policyAccepted", AttributeValue.fromBool(acceptance.policyAccepted()));
    item.put("policyVersion", fromS(acceptance.policyVersion()));
    item.put("sellerId", fromS(acceptance.sellerId()));
    item.put("acceptedAt", fromS(acceptance.acceptedAt().toString()));
    try {
      client.putItem(r -> r.tableName(table).item(item).conditionExpression("attribute_not_exists(pk)"));
    } catch (ConditionalCheckFailedException ignored) {
      // 같은 정책 버전에 대한 첫 동의 시각을 유지한다.
    }
  }

  public void storeSnapshot(SettlementSnapshot order) {
    var snapshot = SettlementDdbItemMapper.snapshot(order);
    try {
      client.putItem(r -> r.tableName(table).item(snapshot).conditionExpression("attribute_not_exists(pk)"));
    } catch (ConditionalCheckFailedException ignored) {
      // 스트림 재전달 또는 이후 주문 상태 변경일 수 있다.
    }
  }

  public void postToLedger(SettlementSnapshot order, Map<String, AttributeValue> saved, Instant confirmedAt) {
    String snapshotKey = "ORDER#" + order.orderId();
    String entry = "LINE#" + order.lineId();
    String sellerMonth = monthKey(saved.get("sellerId").s(), YearMonth.from(confirmedAt.atZone(KOREA)));
    String entryKey = "ENTRY#" + order.orderId() + "#" + order.lineId();
    var ledger = new HashMap<>(saved);
    ledger.putAll(key(sellerMonth, entryKey));
    ledger.put("confirmedAt", fromS(confirmedAt.toString()));
    ledger.put("payoutStatus", fromS(SettlementPayoutStatus.PENDING.name()));
    var put = Put.builder().tableName(table).item(ledger).conditionExpression("attribute_not_exists(pk)").build();
    var summary = Update.builder().tableName(table).key(key(sellerMonth, "SUMMARY"))
        .updateExpression("ADD saleAmount :sale, commission :fee, sellerProceeds :net, pendingAmount :net")
        .expressionAttributeValues(Map.of(":sale", saved.get("saleAmount"), ":fee", saved.get("commission"),
            ":net", saved.get("sellerProceeds"))).build();
    var claim = Update.builder().tableName(table).key(key(snapshotKey, entry))
        .conditionExpression("attribute_not_exists(ledgerKey)")
        .updateExpression("SET ledgerKey = :ledger").expressionAttributeValues(Map.of(":ledger", fromS(sellerMonth))).build();
    client.transactWriteItems(r -> r.transactItems(TransactWriteItem.builder().update(claim).build(),
        TransactWriteItem.builder().put(put).build(), TransactWriteItem.builder().update(summary).build()));
  }

  public void recordManualPayout(String seller, YearMonth month, String entry, String reference,
      String administrator, Instant now, AttributeValue sellerProceeds) {
    String pk = monthKey(seller, month);
    var update = Update.builder().tableName(table).key(key(pk, entry))
        .conditionExpression("payoutStatus = :pending")
        .updateExpression("SET payoutStatus = :paid, payoutReference = :reference, paidAt = :at, recordedBy = :admin")
        .expressionAttributeValues(Map.of(":pending", fromS(SettlementPayoutStatus.PENDING.name()), ":paid", fromS(SettlementPayoutStatus.PAID.name()),
            ":reference", fromS(reference), ":at", fromS(now.toString()), ":admin", fromS(administrator))).build();
    var summary = Update.builder().tableName(table).key(key(pk, "SUMMARY"))
        .updateExpression("ADD pendingAmount :minus, paidAmount :net")
        .expressionAttributeValues(Map.of(":minus", number(-Long.parseLong(sellerProceeds.n())),
            ":net", sellerProceeds)).build();
    client.transactWriteItems(r -> r.transactItems(
        TransactWriteItem.builder().update(update).build(), TransactWriteItem.builder().update(summary).build()));
  }
}

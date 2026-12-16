package com.memecommerce.order.infra.burst.prepare.repository;

import com.memecommerce.order.infra.burst.prepare.mapper.BurstCampaignDdbRequestMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.time.Clock;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

public final class BurstCampaignDdbAdapterV1 {
  private final DynamoDbClient ddb;
  private final String table;
  private final Map<String, AttributeValue> key;
  private final Clock clock;
  public BurstCampaignDdbAdapterV1(
      DynamoDbClient ddb, String table, String campaignId, Clock clock) {
    this.ddb = ddb;
    this.table = table;
    this.key = Map.of(OrderDdbSchema.FIELD_ID, AttributeValue.fromS("CAMPAIGN#" + campaignId));
    this.clock = clock;
  }

  public boolean isClosed() {
    return "CLOSED".equals(
        get().getOrDefault(
            OrderDdbSchema.FIELD_CAMPAIGN_STATUS,
            AttributeValue.fromS("")).s());
  }

  public boolean isCapacityReduced() {
    return Boolean.TRUE.equals(
        get().getOrDefault(
            OrderDdbSchema.FIELD_CAPACITY_REDUCED,
            AttributeValue.fromBool(false)).bool());
  }

  private Map<String, AttributeValue> get() {
    return ddb.getItem(BurstCampaignDdbRequestMapper.buildGetGetItem(this.table, this.key)).item();
  }

  public void close(String reason) {
    ddb.updateItem(
        BurstCampaignDdbRequestMapper.buildCloseUpdateItem(
            this.table, this.key, reason, this.clock));
  }

  public void markCapacityReduced() {
    ddb.updateItem(
        BurstCampaignDdbRequestMapper.buildMarkCapacityReducedUpdateItem(
            this.table, this.key, this.clock));
  }
}

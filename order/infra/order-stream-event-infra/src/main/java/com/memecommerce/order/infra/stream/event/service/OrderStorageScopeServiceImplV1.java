package com.memecommerce.order.infra.stream.event.service;

import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.stream.event.mapper.OrderStorageScopeDdbRequestMapper;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

public final class OrderStorageScopeServiceImplV1 {
  private final ScopeDdbAdapter adapter;
  public OrderStorageScopeServiceImplV1(DynamoDbClient ddb, String table) { this.adapter=new ScopeDdbAdapter(ddb,table); }
  public boolean isBurst(String orderId) { return "BURST".equals(adapter.getScope(orderId)); }
  private static final class ScopeDdbAdapter {
    private final DynamoDbClient ddb; private final String table;
    ScopeDdbAdapter(DynamoDbClient ddb,String table){this.ddb=ddb;this.table=table;}
    String getScope(String id){
      var item=ddb.getItem(OrderStorageScopeDdbRequestMapper.getScope(table, id)).item();
      return item.getOrDefault(OrderDdbSchema.FIELD_STORAGE_SCOPE,AttributeValue.fromS("GENERAL")).s();
    }
  }
}

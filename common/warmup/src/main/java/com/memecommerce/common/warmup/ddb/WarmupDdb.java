package com.memecommerce.common.warmup.ddb;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

/** DDB를 한 번 임시로 시행시켜 ddb를 예열 */
public final class WarmupDdb {
  private WarmupDdb() {}
  public static DynamoDbClient newClient(Region region) {
    var http = ApacheHttpClient.builder()
        .connectionTimeout(Duration.ofMillis(300))
        .socketTimeout(Duration.ofMillis(800))
        .maxConnections(64)
        .tcpKeepAlive(true)
        .build();
    return DynamoDbClient.builder()
        .region(region)
        .httpClient(http)
        .credentialsProvider(DefaultCredentialsProvider.create())
        .build();
  }

  /** PK만 있는 테이블 워밍업 (기존과 동일) */
  public static void warmup(
      DynamoDbClient ddb, String table, String pkName) {
    warmup(ddb, table,
        pkName, AttributeValue.builder().s("__warmup__").build(),
        null,  null);
  }

  /** PK + SK 테이블 워밍업 (SK 이름만 주면 기본 더미 값으로 호출) */
  public static void warmup(
      DynamoDbClient ddb, String table, String pkName, String skName) {
    warmup(ddb, table,
        pkName, AttributeValue.builder().s("__warmup__").build(),
        skName, skName == null || skName.isBlank() ? null : AttributeValue.builder().s("__warmup__").build());
  }

  public static void warmup(
      DynamoDbClient ddb, String table,
      String pkName, AttributeValue pkVal,
      String skName, AttributeValue skVal
  ) {
    try {
      ddb.describeTable(r -> r.tableName(table));
    } catch (Exception ignore) {
      try {
        Map<String, AttributeValue> key = new HashMap<>();
        key.put(pkName, pkVal != null ? pkVal : AttributeValue.builder().s("__warmup__").build());
        if (skName != null && !skName.isBlank() && skVal != null) {
          key.put(skName, skVal);
        }
        ddb.getItem(r -> r
            .tableName(table)
            .consistentRead(false)
            .key(key));
      } catch (Exception ignore2) {}
    }
  }
}

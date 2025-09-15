package com.memecommerce.common.warmup.ddb;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

/** DDB를 한 번 임시로 시행시켜 ddb를 예열 */
public final class WarmupDdb {
  private WarmupDdb() {}
  public static software.amazon.awssdk.services.dynamodb.DynamoDbClient newClient(
      software.amazon.awssdk.regions.Region region) {
    var http = ApacheHttpClient.builder()
        .connectionTimeout(java.time.Duration.ofMillis(300))
        .socketTimeout(java.time.Duration.ofMillis(800))
        .maxConnections(64)
        .tcpKeepAlive(true)
        .build();
    return DynamoDbClient.builder()
        .region(region)
        .httpClient(http)
        .credentialsProvider(DefaultCredentialsProvider.create())
        .build();
  }

  public static void warmup(DynamoDbClient ddb, String table, String pkName) {
    try {
      ddb.describeTable(r -> r.tableName(table));
    } catch (Exception ignore) {
      try {
        ddb.getItem(r -> r.tableName(table)
            .consistentRead(false)
            .key(java.util.Map.of(pkName,
                AttributeValue.builder().s("__warmup__").build())));
      } catch (Exception ignore2) {

      }
    }
  }
}

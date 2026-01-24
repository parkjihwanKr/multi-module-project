package com.memecommerce.inventory.infra.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.inventory.infra.repository.InventoryCrudRepositoryImplV1;
import com.memecommerce.inventory.infra.repository.InventoryTxnRepositoryImplV1;
import com.memecommerce.inventory.port.repository.InventoryCrudRepositoryV1;
import com.memecommerce.inventory.port.repository.InventoryTxnRepositoryV1;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class InventoryRepositoryFactory {

  private static final String ENV_INVENTORY_TABLE =
      System.getenv().getOrDefault(
          "INVENTORY_TABLE_NAME", "memecommerce-inventory");

  private static volatile InventoryCrudRepositoryV1 CRUD_SINGLETON;
  private static volatile InventoryTxnRepositoryV1 TXN_SINGLETON;
  private InventoryRepositoryFactory() {}

  private static DynamoDbEnhancedClient enhancedDdb() {
    return AwsClients.ENH;
  }

  private static DynamoDbClient ddb() {
    return AwsClients.DDB;
  }

  public static InventoryCrudRepositoryV1 fromCrudEnv() {
    InventoryCrudRepositoryV1 local = CRUD_SINGLETON;
    if (local == null) {
      synchronized (InventoryRepositoryFactory.class) {
        local = CRUD_SINGLETON;
        if (local == null) {
          local = buildFromCrudEnv();
          CRUD_SINGLETON = local;
        }
      }
    }
    return local;
  }

  public static InventoryTxnRepositoryV1 fromTxnEnv() {
    InventoryTxnRepositoryV1 local = TXN_SINGLETON;
    if (local == null) {
      synchronized (InventoryRepositoryFactory.class) {
        local = TXN_SINGLETON;
        if (local == null) {
          local = buildFromTxnEnv();
          TXN_SINGLETON = local;
        }
      }
    }
    return local;
  }

  private static InventoryCrudRepositoryV1 buildFromCrudEnv() {
    String tableName = requireEnv(ENV_INVENTORY_TABLE);
    return new InventoryCrudRepositoryImplV1(enhancedDdb(), tableName);
  }

  private static InventoryTxnRepositoryV1 buildFromTxnEnv() {
    String tableName = requireEnv(ENV_INVENTORY_TABLE);
    return new InventoryTxnRepositoryImplV1(ddb(), tableName);
  }

  private static String requireEnv(String key) {
    String v = System.getenv(key);
    if (v == null || v.isBlank()) {
      throw new IllegalStateException("Missing required env: " + key);
    }
    return v.trim();
  }
}

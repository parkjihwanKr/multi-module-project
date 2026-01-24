package com.memecommerce.reservation.infra.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.reservation.infra.repository.InventoryReservationRepositoryImplV1;
import com.memecommerce.reservation.port.repository.InventoryReservationRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class InventoryReservationRepositoryFactory {
  private InventoryReservationRepositoryFactory(){}

  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("RESERVATIONS_TABLE"))
          .orElse("memecommerce-inventory-reservations");

  private static volatile InventoryReservationRepositoryV1 SINGLETON;

  public static DynamoDbEnhancedClient enhancedClient(){
    return AwsClients.ENH;
  }
  private static DynamoDbClient ddb() {
    return AwsClients.DDB;
  }

  public static InventoryReservationRepositoryV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (InventoryReservationServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build();
        }
      }
    }
    return SINGLETON;
  }

  private static InventoryReservationRepositoryV1 build(){
    return new InventoryReservationRepositoryImplV1(enhancedClient() ,ENV_TABLE, ddb());
  }
}

package com.memecommerce.reservation.infra.factory;


import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.infra.repository.InventoryReservationRepositoryImplV1;
import com.memecommerce.reservation.infra.service.InventoryReservationServiceImplV1;
import com.memecommerce.reservation.port.repository.InventoryReservationRepositoryV1;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import java.net.URI;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class InventoryReservationServiceFactory {

  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("RESERVATIONS_TABLE"))
          .orElse("memecommerce-inventory-reservations");

  private static final String ENV_REGION =
      Optional.ofNullable(System.getenv("AWS_REGION"))
          .orElse("ap-northeast-2");

  private static final String ENV_ENDPOINT =
      System.getenv("DYNAMO_ENDPOINT");

  private static volatile InventoryReservationServiceV1 SINGLETON;

  private InventoryReservationServiceFactory() {}

  public static InventoryReservationServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (InventoryReservationServiceFactory.class) {
        if (SINGLETON == null) {
          DynamoDbClient db = defaultDbClient();
          DynamoDbEnhancedClient enhanced = defaultEnhanced(db);
          SINGLETON = build(enhanced, ENV_TABLE, Clock.systemUTC());
        }
      }
    }
    return SINGLETON;
  }

  public static InventoryReservationServiceV1 from(
      DynamoDbEnhancedClient enhanced, String tableName, Clock clock) {
    return build(enhanced, tableName, clock);
  }

  public static InventoryReservationServiceV1 from(
      DynamoDbEnhancedClient enhanced, String tableName) {
    return build(enhanced, tableName, Clock.systemUTC());
  }

  private static InventoryReservationServiceV1 build(
      DynamoDbEnhancedClient enhanced, String tableName, Clock clock) {

    DynamoDbClient db = defaultDbClient();
    InventoryReservationFactory factory = new InventoryReservationFactory(clock);
    InventoryReservationRepositoryV1 repo =
        new InventoryReservationRepositoryImplV1(enhanced, tableName, db);

    return new InventoryReservationServiceImplV1(factory, repo);
  }

  private static DynamoDbClient defaultDbClient() {
    var ddbBuilder = DynamoDbClient.builder()
        .region(Region.of(ENV_REGION))
        .credentialsProvider(DefaultCredentialsProvider.create());

    if (ENV_ENDPOINT != null && !ENV_ENDPOINT.isBlank()) {
      ddbBuilder.endpointOverride(URI.create(ENV_ENDPOINT));
    }
    return ddbBuilder.build();
  }

  private static DynamoDbEnhancedClient defaultEnhanced(DynamoDbClient client) {
    return DynamoDbEnhancedClient.builder().dynamoDbClient(client).build();
  }
}

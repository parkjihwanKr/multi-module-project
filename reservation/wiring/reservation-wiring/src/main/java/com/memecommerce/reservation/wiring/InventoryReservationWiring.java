package com.memecommerce.reservation.wiring;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.infra.port.InventoryReservationCommandOutboundPortImplV1;
import com.memecommerce.reservation.infra.port.InventoryReservationQueryOutboundPortImplV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationAtomicRepositoryImplV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationQueryRepositoryImplV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationTxnRepositoryImplV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationTxnRepositoryV1;
import java.time.Clock;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class InventoryReservationWiring {
  private InventoryReservationWiring() {}

  private static final String ENV_TABLE =
      System.getenv().getOrDefault("ENV_TABLE", "memecommerce-inventory");

  private static volatile Clock cachedClock;
  private static volatile InventoryReservationFactory cachedInventoryReservationFactory;
  private static volatile InventoryReservationCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile InventoryReservationQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile InventoryReservationQueryRepositoryV1 cachedInventoryReservationQueryRepository;
  private static volatile InventoryReservationAtomicRepositoryV1 cachedInventoryReservationAtomicRepository;
  private static volatile InventoryReservationTxnRepositoryV1 cachedInventoryReservationTxnRepository;

  private static DynamoDbEnhancedClient enh() {
    return AwsClients.ENH;
  }

  private static DynamoDbClient ddb() {
    return AwsClients.DDB;
  }

  private static Clock clock() {
    Clock local = cachedClock;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedClock == null) {
        cachedClock = Clock.systemUTC();
      }
      return cachedClock;
    }
  }

  public static InventoryReservationFactory inventoryReservationFactory() {
    InventoryReservationFactory local = cachedInventoryReservationFactory;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationFactory == null) {
        cachedInventoryReservationFactory = new InventoryReservationFactory();
      }
      return cachedInventoryReservationFactory;
    }
  }

  public static InventoryReservationCommandOutboundPortV1 commandOutboundPort() {
    InventoryReservationCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort =
            new InventoryReservationCommandOutboundPortImplV1(
                clock(),
                inventoryReservationFactory(),
                inventoryReservationQueryRepository(),
                inventoryReservationAtomicRepository(),
                inventoryReservationTxnRepository());
      }
      return cachedCommandOutboundPort;
    }
  }

  public static InventoryReservationQueryOutboundPortV1 queryOutboundPort() {
    InventoryReservationQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort =
            new InventoryReservationQueryOutboundPortImplV1(
                clock(),
                inventoryReservationFactory(),
                inventoryReservationQueryRepository(),
                inventoryReservationAtomicRepository());
      }
      return cachedQueryOutboundPort;
    }
  }

  public static InventoryReservationQueryRepositoryV1 inventoryReservationQueryRepository() {
    InventoryReservationQueryRepositoryV1 local = cachedInventoryReservationQueryRepository;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationQueryRepository == null) {
        cachedInventoryReservationQueryRepository =
            new InventoryReservationQueryRepositoryImplV1(enh(), ENV_TABLE);
      }
      return cachedInventoryReservationQueryRepository;
    }
  }

  public static InventoryReservationAtomicRepositoryV1 inventoryReservationAtomicRepository() {
    InventoryReservationAtomicRepositoryV1 local = cachedInventoryReservationAtomicRepository;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationAtomicRepository == null) {
        cachedInventoryReservationAtomicRepository =
            new InventoryReservationAtomicRepositoryImplV1(ddb(), ENV_TABLE);
      }
      return cachedInventoryReservationAtomicRepository;
    }
  }

  public static InventoryReservationTxnRepositoryV1 inventoryReservationTxnRepository() {
    InventoryReservationTxnRepositoryV1 local = cachedInventoryReservationTxnRepository;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationTxnRepository == null) {
        cachedInventoryReservationTxnRepository =
            new InventoryReservationTxnRepositoryImplV1(ddb(), ENV_TABLE);
      }
      return cachedInventoryReservationTxnRepository;
    }
  }
}
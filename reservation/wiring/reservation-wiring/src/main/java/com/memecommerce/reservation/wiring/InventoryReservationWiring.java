package com.memecommerce.reservation.wiring;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.infra.repository.InventoryReservationAtomicRepositoryImplV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationCrudRepositoryImplV1;
import com.memecommerce.reservation.infra.port.InventoryReservationCommandOutboundPortImplV1;
import com.memecommerce.reservation.infra.port.InventoryReservationQueryOutboundPortImplV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationRepositoryImplV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationTxnRepositoryImplV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationCrudRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationTxnRepositoryV1;
import java.time.Clock;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class InventoryReservationWiring {
  private InventoryReservationWiring() {}
  private static volatile Clock cachedClock;
  private static DynamoDbEnhancedClient enh() { return AwsClients.ENH; }
  private static DynamoDbClient ddb() { return AwsClients.DDB; }
  private static final String ENV_TABLE = System.getenv()
      .getOrDefault("ENV_TABLE", "memecommerce-inventory");
  private static volatile InventoryReservationFactory cachedInventoryReservationFactory;
  private static volatile InventoryReservationCommandOutboundPortV1 cachedOutboundPort;
  private static volatile InventoryReservationQueryOutboundPortV1
      cachedInventoryReservationQueryOutboundPort;
  private static volatile InventoryReservationRepositoryV1
      cachedInventoryReservationRepository;
  private static volatile InventoryReservationCrudRepositoryV1
      cachedInventoryReservationCrudRepository;
  private static volatile InventoryReservationAtomicRepositoryV1
      cachedInventoryReservationAtomicRepository;
  private static volatile InventoryReservationTxnRepositoryV1
      cachedInventoryReservationTxnRepository;

  private static Clock clock() {
    Clock local = cachedClock;
    if (local != null) return local;
    synchronized (InventoryReservationWiring.class) {
      if (cachedClock == null) cachedClock = Clock.systemUTC();
      return cachedClock;
    }
  }
  public static InventoryReservationFactory useInventoryReservationFactory(){
    InventoryReservationFactory local = cachedInventoryReservationFactory;
    if (local != null) return local;
    synchronized (InventoryReservationWiring.class) {
      cachedInventoryReservationFactory = new InventoryReservationFactory();

      return cachedInventoryReservationFactory;
    } 
  }

  public static InventoryReservationCommandOutboundPortV1 useOutboundPort() {
    InventoryReservationCommandOutboundPortV1 local = cachedOutboundPort;
    if (local != null) return local;

    synchronized (InventoryReservationWiring.class) {
      if (cachedOutboundPort != null) return cachedOutboundPort;

      // 1) product 내부 outbound(=infra) 구현체 생성
      InventoryReservationFactory inventoryReservationFactory = new InventoryReservationFactory();

      // 2) 조립
      cachedOutboundPort
          = new InventoryReservationCommandOutboundPortImplV1(
              clock(), inventoryReservationFactory,
          useInventoryReservationRepository(), useInventoryReservationTxnRepository());

      return cachedOutboundPort;
    }
  }

  public static InventoryReservationQueryOutboundPortV1 useQueryOutboundPort(){
    InventoryReservationQueryOutboundPortV1 local = cachedInventoryReservationQueryOutboundPort;
    if (local != null) return local;
    synchronized (InventoryReservationWiring.class) {
      cachedInventoryReservationQueryOutboundPort
          = new InventoryReservationQueryOutboundPortImplV1(
              clock(), useInventoryReservationFactory(),
          useInventoryReservationCrudRepository(), useInventoryReservationAtomicRepository());

      return cachedInventoryReservationQueryOutboundPort;
    }
  }

  public static InventoryReservationRepositoryV1 useInventoryReservationRepository(){
    InventoryReservationRepositoryV1 local = cachedInventoryReservationRepository;
    if (local != null) return local;
    synchronized (InventoryReservationWiring.class) {
      cachedInventoryReservationRepository
          = new InventoryReservationRepositoryImplV1(enh(), ENV_TABLE, ddb());

      return cachedInventoryReservationRepository;
    }
  }

  public static InventoryReservationCrudRepositoryV1 useInventoryReservationCrudRepository(){
    InventoryReservationCrudRepositoryV1 local = cachedInventoryReservationCrudRepository;
    if (local != null) return local;
    synchronized (InventoryReservationWiring.class) {
      cachedInventoryReservationCrudRepository
          = new InventoryReservationCrudRepositoryImplV1(enh(), ENV_TABLE);

      return cachedInventoryReservationCrudRepository;
    }
  }

  public static InventoryReservationAtomicRepositoryV1 useInventoryReservationAtomicRepository(){
    InventoryReservationAtomicRepositoryV1 local = cachedInventoryReservationAtomicRepository;
    if (local != null) return local;
    synchronized (InventoryReservationWiring.class) {
      cachedInventoryReservationAtomicRepository
          = new InventoryReservationAtomicRepositoryImplV1(ddb(), ENV_TABLE);

      return cachedInventoryReservationAtomicRepository;
    }
  }

  public static InventoryReservationTxnRepositoryV1 useInventoryReservationTxnRepository(){
    InventoryReservationTxnRepositoryV1 local = cachedInventoryReservationTxnRepository;
    if (local != null) return local;
    synchronized (InventoryReservationWiring.class) {
      cachedInventoryReservationTxnRepository
          = new InventoryReservationTxnRepositoryImplV1(ddb(), ENV_TABLE);

      return cachedInventoryReservationTxnRepository;
    }
  }
}

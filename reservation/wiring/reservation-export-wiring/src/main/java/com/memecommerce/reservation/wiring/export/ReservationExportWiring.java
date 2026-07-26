package com.memecommerce.reservation.wiring.export;

import com.memecommerce.reservation.infra.export.repository.ReservationCommandOutboundDdbAdapterV1;
import com.memecommerce.reservation.infra.export.repository.ReservationQueryDdbOutboundAdapterV1;
import com.memecommerce.reservation.infra.export.service.ReservationCommandOutboundPortImplV1;
import com.memecommerce.reservation.infra.export.service.ReservationQueryOutboundPortImplV1;
import com.memecommerce.reservation.infra.export.validator.ReservationOutboundValidator;
import com.memecommerce.reservation.port.export.service.ReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.service.ReservationQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ReservationExportWiring {
  private ReservationExportWiring(){}

  private static final String RESERVATION_TABLE
      = Optional.ofNullable(System.getenv("RESERVATION_TABLE"))
      .orElse("memeowhub-reservation-dev");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile ReservationQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile ReservationCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile ReservationQueryDdbOutboundAdapterV1 cachedRepository;
  private static volatile ReservationCommandOutboundDdbAdapterV1 cachedAtomicRepository;
  private static volatile ReservationOutboundValidator cachedValidator;
  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static ReservationQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient){
    ReservationQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) {
      return local;
    }
    synchronized (ReservationExportWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new ReservationQueryOutboundPortImplV1(adapter(dynamoDbClient));
      }
      return cachedQueryOutboundPort;
    }
  }

  public static ReservationCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient){
    ReservationCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) {
      return local;
    }
    synchronized (ReservationExportWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort = new ReservationCommandOutboundPortImplV1(
            clock(), commandAdapter(dynamoDbClient));
      }
      return cachedCommandOutboundPort;
    }
  }

  private static ReservationQueryDdbOutboundAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    ReservationQueryDdbOutboundAdapterV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (ReservationExportWiring.class) {
      if (cachedRepository != null) return cachedRepository;
      cachedRepository = new ReservationQueryDdbOutboundAdapterV1(dynamoDbClient, RESERVATION_TABLE, validator());
      return cachedRepository;
    }
  }

  private static ReservationCommandOutboundDdbAdapterV1 commandAdapter(DynamoDbClient dynamoDbClient) {
    ReservationCommandOutboundDdbAdapterV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (ReservationExportWiring.class) {
      if (cachedAtomicRepository != null) return cachedAtomicRepository;
      cachedAtomicRepository = new ReservationCommandOutboundDdbAdapterV1(dynamoDbClient, RESERVATION_TABLE, validator());
      return cachedAtomicRepository;
    }
  }

  private static ReservationOutboundValidator validator() {
    ReservationOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (ReservationExportWiring.class) {
      if (cachedValidator != null) return cachedValidator;
      cachedValidator = new ReservationOutboundValidator();
      return cachedValidator;
    }
  }

}

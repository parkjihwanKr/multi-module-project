package com.memecommerce.reservation.wiring.export;

import com.memecommerce.reservation.infra.export.repository.ReservationCommandOutboundDdbAdapterV1;
import com.memecommerce.reservation.infra.export.repository.ReservationQueryDdbOutboundAdapterV1;
import com.memecommerce.reservation.infra.export.service.ReservationCommandOutboundPortImplV1;
import com.memecommerce.reservation.infra.export.service.ReservationQueryOutboundPortImplV1;
import com.memecommerce.reservation.infra.export.validator.ReservationOutboundValidator;
import com.memecommerce.reservation.port.export.service.ReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.service.ReservationQueryOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ReservationExportWiring {
  private ReservationExportWiring(){}

  private static final String RESERVATION_TABLE
      = Optional.ofNullable(System.getenv("RESERVATION_TABLE"))
      .orElse("memeowhub-reservation-dev");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<ReservationQueryOutboundPortV1> cachedQueryOutboundPort =
      new LazyWiring<>(ReservationExportWiring.class);
  private static final LazyWiring<ReservationCommandOutboundPortV1> cachedCommandOutboundPort =
      new LazyWiring<>(ReservationExportWiring.class);
  private static final LazyWiring<ReservationQueryDdbOutboundAdapterV1> cachedRepository =
      new LazyWiring<>(ReservationExportWiring.class);
  private static final LazyWiring<ReservationCommandOutboundDdbAdapterV1> cachedAtomicRepository =
      new LazyWiring<>(ReservationExportWiring.class);
  private static final LazyWiring<ReservationOutboundValidator> cachedValidator =
      new LazyWiring<>(ReservationExportWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static ReservationQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return cachedQueryOutboundPort.get(
        () -> new ReservationQueryOutboundPortImplV1(adapter(dynamoDbClient)));
  }

  public static ReservationCommandOutboundPortV1 commandOutboundPort(
      DynamoDbClient dynamoDbClient) {
    return cachedCommandOutboundPort.get(
        () -> new ReservationCommandOutboundPortImplV1(clock(), commandAdapter(dynamoDbClient)));
  }

  private static ReservationQueryDdbOutboundAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedRepository.get(
        () ->
            new ReservationQueryDdbOutboundAdapterV1(
                dynamoDbClient, RESERVATION_TABLE, validator()));
  }

  private static ReservationCommandOutboundDdbAdapterV1 commandAdapter(
      DynamoDbClient dynamoDbClient) {
    return cachedAtomicRepository.get(
        () ->
            new ReservationCommandOutboundDdbAdapterV1(
                dynamoDbClient, RESERVATION_TABLE, validator()));
  }

  private static ReservationOutboundValidator validator() {
    return cachedValidator.get(() -> new ReservationOutboundValidator());
  }
}

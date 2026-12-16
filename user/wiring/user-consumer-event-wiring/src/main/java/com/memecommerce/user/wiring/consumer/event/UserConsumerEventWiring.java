package com.memecommerce.user.wiring.consumer.event;

import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.emoji.wiring.export.EmojiExportWiring;
import com.memecommerce.memeemoji.wiring.export.MemeEmojiExportWiring;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.payment.wiring.export.PaymentExportWiring;
import com.memecommerce.product.wiring.export.ProductExportWiring;
import com.memecommerce.promotion.wiring.export.PromotionExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.user.app.UserConsumerEventApplicationServiceImplV1;
import com.memecommerce.user.contract.app.UserConsumerEventApplicationServiceV1;
import com.memecommerce.user.infra.consumer.event.repository.UserConsumerEventDdbAdapterV1;
import com.memecommerce.user.infra.consumer.event.service.UserConsumerEventServiceImplV1;
import com.memecommerce.user.port.consumer.event.service.UserConsumerEventServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class UserConsumerEventWiring {

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final String USERS_TABLE =
      Optional.ofNullable(System.getenv("USERS_TABLE"))
          .orElse("memeowhub-users");

  private static final LazyWiring<UserConsumerEventApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(UserConsumerEventWiring.class);

  private static final LazyWiring<UserConsumerEventServiceV1> cachedService =
      new LazyWiring<>(UserConsumerEventWiring.class);
  private static final LazyWiring<UserConsumerEventDdbAdapterV1> cachedDdbAdapter =
      new LazyWiring<>(UserConsumerEventWiring.class);

  private UserConsumerEventWiring() {}

  public static UserConsumerEventApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new UserConsumerEventApplicationServiceImplV1(
              service(dynamoDbClient),
              FileExportWiring.outboundPort(dynamoDbClient),
              ProductExportWiring.commandOutboundPort(dynamoDbClient),
              OrderExportWiring.commandOutboundPort(dynamoDbClient),
              PaymentExportWiring.paymentOutboundPort(dynamoDbClient),
              PromotionExportWiring.commandOutboundPort(dynamoDbClient),
              EmojiExportWiring.commandOutboundPort(dynamoDbClient),
              MemeEmojiExportWiring.commandOutboundPort(dynamoDbClient));
        });
  }

  private static UserConsumerEventServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () -> new UserConsumerEventServiceImplV1(UTC_CLOCK, ddbAdapter(dynamoDbClient)));
  }

  private static UserConsumerEventDdbAdapterV1 ddbAdapter(DynamoDbClient dynamoDbClient) {
    return cachedDdbAdapter.get(
        () -> new UserConsumerEventDdbAdapterV1(dynamoDbClient, USERS_TABLE));
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}

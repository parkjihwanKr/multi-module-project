package com.memecommerce.order.wiring.burst.prepare;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.wiring.export.CommerceCatalogExportWiring;
import com.memecommerce.order.app.burst.prepare.BurstPrepareEmojiItemOrderApplicationServiceImplV1;
import com.memecommerce.order.app.burst.prepare.EnqueueEmojiItemOrderService;
import com.memecommerce.order.app.burst.prepare.GetEmojiItemOrderStatusService;
import com.memecommerce.order.app.burst.prepare.policy.BurstPrepareEmojiItemOrderPolicy;
import com.memecommerce.order.contract.app.BurstPrepareEmojiItemOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.EnqueueEmojiItemOrderUseCase;
import com.memecommerce.order.contract.app.GetEmojiItemOrderStatusUseCase;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.burst.prepare.service.BurstPrepareEmojiItemOrderServiceImplV1;
import com.memecommerce.order.infra.ddb.repository.OrderLineDdbAdapterV1;
import com.memecommerce.order.infra.prepare.queue.EmojiItemOrderMessageServiceImplV1;
import com.memecommerce.order.infra.prepare.queue.EmojiItemOrderQueueServiceImplV1;
import com.memecommerce.order.infra.prepare.queue.OrderQueueReceiptDdbAdapterV1;
import com.memecommerce.order.infra.prepare.queue.OrderQueueSqsAdapterV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter;
import com.memecommerce.platform.aws.sqs.SqsClients;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class BurstPrepareEmojiItemOrderWiring {
  private static final LazyWiring<BurstPrepareEmojiItemOrderApplicationServiceV1> cached =
      new LazyWiring<>(BurstPrepareEmojiItemOrderWiring.class);

  private BurstPrepareEmojiItemOrderWiring() {}

  public static BurstPrepareEmojiItemOrderApplicationServiceV1 applicationService() {
    return cached.get(
        () -> {
          var ddb = AwsDdbClients.ddbClient();
          var mapper = OrderBurstJsonMapper.initialize("BurstPrepareEmojiItemOrderWiring");
          var clock = Clock.systemUTC();
          return new BurstPrepareEmojiItemOrderApplicationServiceImplV1(
              queue(ddb, clock, mapper),
              new BurstPrepareEmojiItemOrderServiceImplV1(
                  new OrderLineDdbAdapterV1(
                      ddb, env("ORDERS_TABLE"), env("OUTBOX_ORDERS_TABLE"), null),
                  new OrderFactory(),
                  clock),
              CommerceCatalogExportWiring.outboundPort(ddb),
              new EmojiItemOrderMessageServiceImplV1(mapper),
              new BurstPrepareEmojiItemOrderPolicy());
        });
  }

  public static GetEmojiItemOrderStatusUseCase statusQuery() {
    return new GetEmojiItemOrderStatusService(receipts(AwsDdbClients.ddbClient())::getEmojiItemStatus);
  }

  public static EnqueueEmojiItemOrderUseCase enqueueService() {
    var ddb = AwsDdbClients.ddbClient();
    var mapper = OrderBurstJsonMapper.initialize("BurstPrepareEmojiItemOrderWiring");
    return new EnqueueEmojiItemOrderService(
        queue(ddb, Clock.systemUTC(), mapper), new EmojiItemOrderMessageServiceImplV1(mapper));
  }

  private static OrderQueueReceiptDdbAdapterV1 receipts(DynamoDbClient ddb) {
    return new OrderQueueReceiptDdbAdapterV1(ddb, env("EMOJI_ITEM_ORDER_QUEUE_TABLE"));
  }

  private static EmojiItemOrderQueueServiceImplV1 queue(
      DynamoDbClient ddb, Clock clock, ObjectMapper mapper) {
    var retries = new RetryTaskDdbAdapter(ddb, env("EMOJI_ITEM_ORDER_RETRY_TABLE"), clock, 4);
    return new EmojiItemOrderQueueServiceImplV1(
        receipts(ddb),
        new OrderQueueSqsAdapterV1(SqsClients.sqs(), env("EMOJI_ITEM_ORDER_QUEUE_URL")),
        retries, clock, mapper);
  }

  private static String env(String name) {
    var value = System.getenv(name);
    if (value == null || value.isBlank()) throw new IllegalStateException(name + " 설정이 필요합니다.");
    return value;
  }
}

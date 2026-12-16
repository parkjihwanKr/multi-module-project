package com.memecommerce.order.wiring.burst.prepare;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.wiring.export.CommerceCatalogExportWiring;
import com.memecommerce.order.app.burst.prepare.CostOptimizedBurstPrepareEmojiItemOrderApplicationServiceImplV1;
import com.memecommerce.order.app.burst.prepare.EnqueueEmojiItemOrderService;
import com.memecommerce.order.app.burst.prepare.GetEmojiItemOrderStatusService;
import com.memecommerce.order.app.burst.prepare.policy.BurstPrepareEmojiItemOrderPolicy;
import com.memecommerce.order.contract.app.CostOptimizedBurstEmojiItemOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.EnqueueEmojiItemOrderUseCase;
import com.memecommerce.order.contract.app.GetEmojiItemOrderStatusUseCase;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.burst.prepare.service.CostOptimizedBurstPrepareEmojiItemOrderServiceImplV1;
import com.memecommerce.order.infra.ddb.repository.OrderLineDdbAdapterV1;
import com.memecommerce.order.infra.prepare.queue.CostOptimizedEmojiItemOrderQueueServiceImplV1;
import com.memecommerce.order.infra.prepare.queue.EmojiItemOrderMessageServiceImplV1;
import com.memecommerce.order.infra.prepare.queue.OrderQueueReceiptDdbAdapterV1;
import com.memecommerce.order.infra.prepare.queue.OrderQueueSqsAdapterV1;
import com.memecommerce.platform.aws.ddb.CostOptimizedDdbClients;
import com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter;
import com.memecommerce.platform.aws.sqs.SqsClients;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class CostOptimizedBurstPrepareEmojiItemOrderWiring {
  private static final LazyWiring<CostOptimizedBurstEmojiItemOrderApplicationServiceV1> cached =
      new LazyWiring<>(CostOptimizedBurstPrepareEmojiItemOrderWiring.class);

  private CostOptimizedBurstPrepareEmojiItemOrderWiring() {}

  public static CostOptimizedBurstEmojiItemOrderApplicationServiceV1 applicationService() {
    return cached.get(
        () -> {
          var ddb = CostOptimizedDdbClients.ddbClient();
          var mapper =
              OrderBurstJsonMapper.initialize("CostOptimizedBurstPrepareEmojiItemOrderWiring");
          var clock = Clock.systemUTC();
          return new CostOptimizedBurstPrepareEmojiItemOrderApplicationServiceImplV1(
              queue(ddb, clock, mapper),
              new CostOptimizedBurstPrepareEmojiItemOrderServiceImplV1(
                  new OrderLineDdbAdapterV1(
                      ddb, env("ORDERS_TABLE"), env("OUTBOX_ORDERS_TABLE"), null),
                  new OrderFactory(),
                  clock),
              CommerceCatalogExportWiring.outboundPort(ddb),
              new EmojiItemOrderMessageServiceImplV1(mapper),
              new BurstPrepareEmojiItemOrderPolicy(),
              positive("EMOJI_ITEM_ORDER_MAX_ATTEMPTS", 6));
        });
  }

  public static GetEmojiItemOrderStatusUseCase statusQuery() {
    return new GetEmojiItemOrderStatusService(receipts(CostOptimizedDdbClients.ddbClient())::getEmojiItemStatus);
  }

  public static EnqueueEmojiItemOrderUseCase enqueueService() {
    var ddb = CostOptimizedDdbClients.ddbClient();
    var mapper = OrderBurstJsonMapper.initialize("CostOptimizedBurstPrepareEmojiItemOrderWiring");
    return new EnqueueEmojiItemOrderService(
        queue(ddb, Clock.systemUTC(), mapper), new EmojiItemOrderMessageServiceImplV1(mapper));
  }

  private static OrderQueueReceiptDdbAdapterV1 receipts(DynamoDbClient ddb) {
    return new OrderQueueReceiptDdbAdapterV1(ddb, env("EMOJI_ITEM_ORDER_QUEUE_TABLE"));
  }

  private static CostOptimizedEmojiItemOrderQueueServiceImplV1 queue(
      DynamoDbClient ddb, Clock clock, ObjectMapper mapper) {
    var retries = new RetryTaskDdbAdapter(
        ddb,
        env("EMOJI_ITEM_ORDER_RETRY_TABLE"),
        clock,
        positive("EMOJI_ITEM_ORDER_MAX_ATTEMPTS", 6));
    return new CostOptimizedEmojiItemOrderQueueServiceImplV1(
        receipts(ddb),
        new OrderQueueSqsAdapterV1(SqsClients.sqs(), env("EMOJI_ITEM_ORDER_QUEUE_URL")),
        retries,
        clock,
        mapper,
        Duration.ofSeconds(positive("EMOJI_ITEM_ORDER_RETRY_DEADLINE_SECONDS", 600)));
  }

  private static int positive(String name, int fallback) {
    String raw = System.getenv(name);
    int value = raw == null ? fallback : Integer.parseInt(raw);
    if (value < 1) throw new IllegalArgumentException(name + " must be positive");
    return value;
  }

  private static String env(String name) {
    var value = System.getenv(name);
    if (value == null || value.isBlank()) throw new IllegalStateException(name + " 설정이 필요합니다.");
    return value;
  }
}

package com.memecommerce.order.wiring.prepare;

import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.infra.prepare.queue.ProductOrderQueueAdapter;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.sqs.SqsClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;

public final class ProductOrderQueueWiring {
  private static final LazyWiring<ProductOrderQueuePort> cached =
      new LazyWiring<>(ProductOrderQueueWiring.class);

  private ProductOrderQueueWiring() {}

  public static com.memecommerce.order.contract.app.ProductOrderQueueApplicationServiceV1 intake() {
    return new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue(),
        PrepareOrderWiring::applicationService,
        new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(JsonMapperFactory.defaultMapper()));
  }

  private static ProductOrderQueuePort queue() {
    return cached.get(
        () ->
            new ProductOrderQueueAdapter(
                AwsDdbClients.ddbClient(),
                SqsClients.sqs(),
                JsonMapperFactory.defaultMapper(),
                requiredEnv("ORDER_PREPARE_QUEUE_TABLE"),
                requiredEnv("ORDER_PREPARE_QUEUE_URL"),
                Clock.systemUTC()));
  }

  private static String requiredEnv(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) throw new IllegalStateException(name + " 설정이 필요합니다.");
    return value;
  }
}

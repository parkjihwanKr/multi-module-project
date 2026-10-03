package com.memecommerce.order.wiring.prepare;

import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.infra.prepare.queue.ProductOrderQueueAdapter;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.sqs.SqsClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.time.Clock;

public final class ProductOrderQueueWiring {
  private static volatile ProductOrderQueuePort cached;

  private ProductOrderQueueWiring() {}

  public static ProductOrderQueuePort queue() {
    ProductOrderQueuePort local = cached;
    if (local != null) return local;
    synchronized (ProductOrderQueueWiring.class) {
      if (cached == null) {
        cached =
            new ProductOrderQueueAdapter(
                AwsDdbClients.ddbClient(),
                SqsClients.sqs(),
                JsonMapperFactory.defaultMapper(),
                requiredEnv("ORDER_PREPARE_QUEUE_TABLE"),
                requiredEnv("ORDER_PREPARE_QUEUE_URL"),
                Clock.systemUTC());
      }
      return cached;
    }
  }

  private static String requiredEnv(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) throw new IllegalStateException(name + " 설정이 필요합니다.");
    return value;
  }
}

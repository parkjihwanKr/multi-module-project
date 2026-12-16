package com.memecommerce.order.wiring.burst.prepare;
import com.memecommerce.order.app.burst.prepare.BurstPrepareProductOrderApplicationServiceImplV1;
import com.memecommerce.order.app.burst.prepare.CampaignAwareBurstPrepareApplicationService;
import com.memecommerce.order.app.burst.prepare.policy.BurstPrepareProductOrderPolicy;
import com.memecommerce.order.contract.app.BurstPrepareProductOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.infra.burst.prepare.service.BurstPrepareProductOrderServiceImplV1;
import com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.inventory.wiring.export.InventoryExportWiring;
import com.memecommerce.order.infra.ddb.repository.OrderLineDdbAdapterV1;
import com.memecommerce.order.infra.prepare.queue.BurstProductOrderQueueServiceImplV1;
import com.memecommerce.order.infra.prepare.queue.OrderQueueReceiptDdbAdapterV1;
import com.memecommerce.order.infra.prepare.queue.OrderQueueSqsAdapterV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter;
import com.memecommerce.platform.aws.sqs.SqsClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.wiring.export.ProductExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
public final class BurstPrepareProductOrderWiring {
  private BurstPrepareProductOrderWiring() {}

  private static final LazyWiring<BurstPrepareProductOrderApplicationServiceV1> cached =
      new LazyWiring<>(BurstPrepareProductOrderWiring.class);
  private static final LazyWiring<ProductOrderQueuePort> cachedQueue =
      new LazyWiring<>(BurstPrepareProductOrderWiring.class);
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static ProductOrderQueuePort queue() {
    return cachedQueue.get(
        () -> {
          var ddb = AwsDdbClients.ddbClient();
          return new BurstProductOrderQueueServiceImplV1(
              new OrderQueueReceiptDdbAdapterV1(ddb, env("ORDER_PREPARE_QUEUE_TABLE")),
              new OrderQueueSqsAdapterV1(SqsClients.sqs(), env("ORDER_PREPARE_QUEUE_URL")),
              new RetryTaskDdbAdapter(ddb, env("ORDER_RETRY_TABLE"), UTC_CLOCK, 4),
              UTC_CLOCK,
              JsonMapperFactory.defaultMapper());
        });
  }

  public static BurstPrepareProductOrderApplicationServiceV1 applicationService() {
    return cached.get(
        () -> {
          var ddb = AwsDdbClients.ddbClient();
          var application =
              new BurstPrepareProductOrderApplicationServiceImplV1(
                  queue(),
                  new BurstPrepareProductOrderServiceImplV1(
                      new OrderLineDdbAdapterV1(
                          ddb,
                          env("ORDERS_TABLE"),
                          env("OUTBOX_ORDERS_TABLE"),
                          env("RESERVATION_TABLE_NAME"),
                          env("ORDER_RETRY_TABLE")),
                      new OrderFactory(),
                      UTC_CLOCK),
                  ProductExportWiring.queryOutboundPort(ddb),
                  UserExportWiring.useOutboundPort(ddb),
                  new BurstPrepareProductOrderPolicy(),
                  UTC_CLOCK,
                  limit("BURST_MAX_QUANTITY", 2),
                  limit("BURST_MAX_ORDERS_PER_BUYER", 1),
                  new ProductOrderMessageServiceImplV1(JsonMapperFactory.defaultMapper()),
                  InventoryExportWiring.orderTxnOutboundPort(ddb));
          return OrderBurstOperationsWiring.campaignEnabled()
              ? new CampaignAwareBurstPrepareApplicationService(
                  application, OrderBurstOperationsWiring.campaign())
              : application;
        });
  }

  private static int limit(String name, int fallback) {
    var value = System.getenv(name);
    int limit = value == null ? fallback : Integer.parseInt(value);
    if (limit < 1) throw new IllegalStateException(name + " 설정이 올바르지 않습니다.");
    return limit;
  }

  private static String env(String name) {
    var value = System.getenv(name);
    if (value == null || value.isBlank()) throw new IllegalStateException(name + " 설정이 필요합니다.");
    return value;
  }
}

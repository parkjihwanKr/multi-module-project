package com.memecommerce.payment.adapters.lambda.burst.confirm;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.StreamRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.cart.port.export.service.CartOutboundPortV1;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.GrantPurchasedEmojiItemEntitlementCommand;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiCommandOutboundPortV1;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.order.adapters.lambda.burst.prepare.BurstProductOrderFixture;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.payment.adapters.lambda.ConfirmPaymentHandlerV2;
import com.memecommerce.payment.adapters.lambda.event.PaymentOutboxConsumerHandler;
import com.memecommerce.payment.adapters.lambda.event.PaymentOutboxStreamHandler;
import com.memecommerce.payment.app.ConfirmOrderPaymentApplicationServiceImplV1;
import com.memecommerce.payment.app.PaymentProviderGatewayServiceImplV1;
import com.memecommerce.payment.app.event.PaymentEventApplicationServiceImplV1;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicyImplV1;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.infra.repository.PaymentAtomicDdbAdapterV1;
import com.memecommerce.payment.infra.repository.PaymentOutboxDdbAdapterV1;
import com.memecommerce.payment.infra.repository.PaymentTxnDdbAdapterV2;
import com.memecommerce.payment.infra.service.PaymentCommandServiceImplV1;
import com.memecommerce.payment.infra.service.PaymentOutboxProcessorServiceImplV1;
import com.memecommerce.payment.infra.toss.client.TossPaymentsClient;
import com.memecommerce.payment.infra.toss.service.TossPaymentGatewayAdapterV1;
import com.memecommerce.payment.infra.validator.PaymentOutboxValidator;
import com.memecommerce.payment.infra.validator.PaymentValidator;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.promotion.port.export.service.PromotionCommandOutboundPortV1;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class EmojiPaymentLoadTest {
  private static final ObjectMapper JSON = JsonMapperFactory.defaultMapper();
  private static final int REQUESTS = 50;
  private static final int ROUNDS = 5;
  private static final int STUB_DELAY_MS = 30;
  private static final int CONSUMER_BATCH = 10;
  private static final String STUB_KEY = "local-payment-load-stub";

  // General and Cost Optimizer reuse the shared Payment stack with identical defaults.
  // Best Practice deploy-all raises the shared Payment stream batch and consumer cap to 10.
  private enum Profile {
    GENERAL(1, 2), COST_OPTIMIZER(1, 2), BEST_PRACTICE(10, 10);

    final int streamBatch;
    final int consumerConcurrency;

    Profile(int streamBatch, int consumerConcurrency) {
      this.streamBatch = streamBatch;
      this.consumerConcurrency = consumerConcurrency;
    }
  }

  private record Sample(
      Profile profile, int round, int streamBatch, int consumerConcurrency, int requests,
      int approved, int completed, int entitlementGrants, int stubCalls,
      double approvalP95Ms, double allApprovedMs, double allCompletedMs) {}

  @Test
  @Timeout(120)
  void measuresFiveLocalSamplesPerPaymentProfile() throws Exception {
    var stubWorkers = Executors.newFixedThreadPool(REQUESTS);
    var stub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), REQUESTS);
    var seen = ConcurrentHashMap.<String>newKeySet();
    stub.setExecutor(stubWorkers);
    stub.createContext("/v1/payments/confirm", exchange -> confirm(exchange, seen));
    stub.start();
    try {
      var provider = new PaymentProviderGatewayServiceImplV1(new TossPaymentGatewayAdapterV1(
          new TossPaymentsClient("http://127.0.0.1:" + stub.getAddress().getPort(), STUB_KEY, Duration.ofSeconds(5))));
      for (var profile : Profile.values()) measure(profile, 0, provider, seen);
      var samples = new ArrayList<Sample>();
      var profiles = Profile.values();
      for (int round = 1; round <= ROUNDS; round++) {
        for (int shift = 0; shift < profiles.length; shift++) {
          samples.add(measure(profiles[(round - 1 + shift) % profiles.length], round, provider, seen));
        }
      }
      var report = Path.of("build/reports/burst-process/emoji-payment-load-local.json");
      Files.createDirectories(report.getParent());
      JSON.writerWithDefaultPrettyPrinter().writeValue(report.toFile(),
          Map.of("environment", "LOCAL_CFN_PROFILE", "requestsPerRound", REQUESTS, "roundsPerProfile", ROUNDS,
              "pgStubDelayMs", STUB_DELAY_MS, "sqsBatchSize", CONSUMER_BATCH, "samples", samples));
    } finally {
      stub.stop(0);
      stubWorkers.shutdownNow();
    }
  }

  private static void confirm(HttpExchange exchange, Set<String> seen) throws IOException {
    try (exchange) {
      var headers = exchange.getRequestHeaders();
      var key = headers.getFirst("Idempotency-Key");
      var auth = "Basic " + Base64.getEncoder().encodeToString((STUB_KEY + ":").getBytes(StandardCharsets.UTF_8));
      if (!"POST".equals(exchange.getRequestMethod()) || !"/v1/payments/confirm".equals(exchange.getRequestURI().getPath())
          || !auth.equals(headers.getFirst("Authorization")) || key == null) {
        exchange.sendResponseHeaders(400, -1);
        return;
      }
      var request = JSON.readTree(exchange.getRequestBody());
      if (!request.path("paymentKey").asText().equals("stub-" + request.path("orderId").asText())
          || request.path("amount").asInt() != 10 || !seen.add(key)) {
        exchange.sendResponseHeaders(409, -1);
        return;
      }
      try {
        Thread.sleep(STUB_DELAY_MS);
      } catch (InterruptedException failure) {
        Thread.currentThread().interrupt();
        exchange.sendResponseHeaders(503, -1);
        return;
      }
      var body = JSON.writeValueAsBytes(Map.of("status", "DONE", "totalAmount", 10, "currency", "KRW",
          "method", "CARD", "approvedAt", "2020-01-01T00:00:00Z"));
      exchange.getResponseHeaders().set("Content-Type", "application/json");
      exchange.sendResponseHeaders(200, body.length);
      exchange.getResponseBody().write(body);
    }
  }

  private Sample measure(Profile profile, int round, PaymentProviderGatewayServiceImplV1 provider, Set<String> seen)
      throws Exception {
    var clock = Clock.systemUTC();
    var storage = new LocalPaymentStorage();
    var context = mock(Context.class);
    when(context.getRemainingTimeInMillis()).thenReturn(30000);
    when(context.getLogger()).thenReturn(mock(LambdaLogger.class));
    var orders = mock(OrderOutboundPortV1.class);
    var entitlement = mock(EmojiItemEntitlementCommandOutboundPortV1.class);
    var emoji = mock(EmojiQueryOutboundPortV1.class);
    var paidOrders = ConcurrentHashMap.<String>newKeySet();
    var grants = ConcurrentHashMap.<String>newKeySet();
    var prepared = new ConcurrentHashMap<String, OrderSnapshot>();
    when(orders.getById(anyString())).thenAnswer(call -> prepared.get(call.getArgument(0)));
    doAnswer(call -> {
      assertTrue(paidOrders.add(call.getArgument(0)));
      return null;
    }).when(orders).completeLinePayment(anyString(), anyString());
    when(emoji.getSnapshotById("fixture-emoji")).thenReturn(EmojiPackSnapshot.builder()
        .name("fixture-emoji").description("local load").primaryImageKey("fixture.png")
        .imageKeys(List.of("fixture.png")).build());
    doAnswer(call -> {
      GrantPurchasedEmojiItemEntitlementCommand command = call.getArgument(0);
      assertTrue(paidOrders.contains(command.getOrderId()));
      assertTrue(grants.add(command.getOrderId()));
      return null;
    }).when(entitlement).grantPurchasedItem(any());

    var commands = new PaymentCommandServiceImplV1(clock, new PaymentFactory(),
        new PaymentAtomicDdbAdapterV1(storage.ddb, "payments", new PaymentValidator()),
        new PaymentTxnDdbAdapterV2(storage.ddb, "payments", "payment-outbox"));
    var processor = new PaymentOutboxProcessorServiceImplV1(clock,
        new PaymentOutboxDdbAdapterV1(storage.ddb, "payment-outbox", new PaymentOutboxValidator()),
        new SqsEventPublisher(storage.sqs, JSON), "https://sqs.local/payment-outbox");
    var confirm = new ConfirmPaymentHandlerV2(new ConfirmOrderPaymentApplicationServiceImplV1(
        new ConfirmPaymentPolicyImplV1(), commands, provider, () -> orders));
    var events = new PaymentEventApplicationServiceImplV1(commands, processor,
        mock(PaymentOutboundPortV1.class), provider, entitlement, emoji, mock(MemeEmojiQueryOutboundPortV1.class),
        mock(MemeEmojiCommandOutboundPortV1.class), orders, mock(PromotionCommandOutboundPortV1.class),
        mock(CartOutboundPortV1.class), clock);
    var stream = new PaymentOutboxStreamHandler(events);
    var consumer = new PaymentOutboxConsumerHandler(events);
    var approvalTasks = new ArrayList<Callable<Long>>();
    var suffix = UUID.randomUUID().toString();
    int requestCount = round == 0 ? 1 : REQUESTS;
    for (int i = 0; i < requestCount; i++) {
      var orderId = suffix + "-" + i;
      var sub = "fixture-buyer-" + i;
      var idempotencyKey = UUID.randomUUID().toString();
      prepared.put(orderId, OrderSnapshot.builder().id(orderId).orderType("EMOJI").orderedSub(sub)
          .idempotencyKey(UUID.randomUUID().toString()).totalPrice(BigDecimal.TEN).status("PAYMENT_PENDING")
          .lines(List.of(new OrderSnapshot.Line("EMOJI", "fixture-emoji", 1, null))).build());
      var event = BurstProductOrderFixture.event(sub, idempotencyKey, 1);
      event.setBody(JSON.writeValueAsString(Map.of("orderId", orderId, "providerCode", "TOSS",
          "paymentKey", "stub-" + orderId, "currency", "KRW")));
      approvalTasks.add(() -> {
        long started = System.nanoTime();
        var response = confirm.handleRequest(event, context);
        long elapsed = System.nanoTime() - started;
        assertEquals(200, response.getStatusCode(), response.getBody());
        var data = JSON.readTree(response.getBody()).path("data");
        assertEquals(orderId, data.path("orderId").asText());
        assertEquals("DONE", data.path("providerStatus").asText());
        return elapsed;
      });
    }

    int before = seen.size();
    var executor = Executors.newFixedThreadPool(requestCount);
    var ready = new CountDownLatch(requestCount);
    var go = new CountDownLatch(1);
    long started;
    long allApproved;
    var times = new long[requestCount];
    try {
      var futures = approvalTasks.stream().map(task -> executor.submit(() -> {
        ready.countDown();
        assertTrue(go.await(5, TimeUnit.SECONDS));
        return task.call();
      })).toList();
      assertTrue(ready.await(5, TimeUnit.SECONDS));
      started = System.nanoTime();
      go.countDown();
      for (int i = 0; i < times.length; i++) times[i] = futures.get(i).get(8, TimeUnit.SECONDS);
      allApproved = System.nanoTime() - started;
    } finally {
      go.countDown();
      executor.shutdownNow();
    }
    assertEquals(requestCount, storage.syncCommits);
    assertEquals(requestCount, seen.size() - before);

    var outboxes = List.copyOf(storage.outboxes().keySet());
    for (int offset = 0; offset < outboxes.size(); offset += profile.streamBatch) {
      var message = new DynamodbEvent();
      message.setRecords(outboxes.subList(offset, Math.min(outboxes.size(), offset + profile.streamBatch)).stream().map(id -> {
        var record = new DynamodbEvent.DynamodbStreamRecord();
        record.setEventName("INSERT");
        record.setDynamodb(new StreamRecord().withNewImage(Map.of("id", new AttributeValue().withS(id))));
        return record;
      }).toList());
      stream.handleRequest(message, context);
    }
    assertEquals(requestCount, storage.messages.size());

    var consumers = Executors.newFixedThreadPool(profile.consumerConcurrency);
    long allCompleted;
    try {
      var batches = IntStream.iterate(0, offset -> offset < storage.messages.size(), offset -> offset + CONSUMER_BATCH)
          .mapToObj(offset -> {
            var message = new SQSEvent();
            message.setRecords(List.copyOf(storage.messages.subList(offset,
                Math.min(storage.messages.size(), offset + CONSUMER_BATCH))));
            return consumers.submit(() ->
                assertTrue(consumer.handleRequest(message, context).getBatchItemFailures().isEmpty()));
          }).toList();
      for (var future : batches) future.get(8, TimeUnit.SECONDS);
      allCompleted = System.nanoTime() - started;
    } finally {
      consumers.shutdownNow();
    }

    assertEquals(prepared.keySet(), paidOrders);
    assertEquals(prepared.keySet(), grants);
    assertEquals(requestCount, storage.asyncCommits);
    assertTrue(storage.payments().values().stream().allMatch(row -> "SUCCEEDED".equals(row.get("status").s())));
    assertTrue(storage.outboxes().values().stream().allMatch(row -> "DONE".equals(row.get("status").s())));
    Arrays.sort(times);
    return new Sample(profile, round, profile.streamBatch, profile.consumerConcurrency, requestCount,
        storage.syncCommits, storage.asyncCommits, grants.size(), seen.size() - before,
        times[(int) Math.ceil(times.length * .95) - 1] / 1e6, allApproved / 1e6, allCompleted / 1e6);
  }
}

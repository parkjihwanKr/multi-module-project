package com.memecommerce.order.adapters.lambda.burst.prepare;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 명시적인 liveBurstLoadTest 실행에서만 실제 주문을 생성한다. PG 승인은 호출하지 않는다. */
@Tag("live")
class BurstProductOrderLiveLoadTest {
  record Result(int index, String requestId, int status, long dispatchMs, long latencyMs) {}

  @ParameterizedTest(name = "live: 50 API arrivals over {0} seconds")
  @ValueSource(ints = {5, 1})
  void deployedApiAcceptsAndCompletesFiftyOrders(int seconds) throws Exception {
    var mapper = JsonMapperFactory.defaultMapper();
    String base = System.getenv("BURST_LIVE_API_URL").replaceAll("/$", "");
    assertTrue(base.startsWith("https://"));
    JsonNode actors = mapper.readTree(Files.readString(Path.of(System.getenv("BURST_LIVE_ACTORS_FILE"))));
    assertTrue(actors.isArray() && actors.size() == 50, "서로 다른 테스트 사용자 50명이 필요합니다.");
    Set<String> subs = new HashSet<>();
    for (JsonNode actor : actors) {
      assertTrue(subs.add(actor.path("sub").asText()), "테스트 사용자 sub는 중복될 수 없습니다.");
      assertFalse(actor.path("cookie").asText().isBlank());
    }
    String[] products = System.getenv("BURST_LIVE_PRODUCTS").split(",");
    assertEquals(2, products.length, "5초·1초 시나리오는 서로 다른 새 상품을 사용합니다.");
    assertNotEquals(products[0].trim(), products[1].trim());
    String productId = products[seconds == 5 ? 0 : 1].trim();
    String price = Objects.requireNonNullElse(System.getenv("BURST_LIVE_UNIT_PRICE"), "100");
    String payload = mapper.writeValueAsString(Map.of("productId", productId, "unitPrice", price,
        "quantity", 2, "useProfileShippingInfo", false, "recipientName", "부하 테스트",
        "recipientPhoneNumber", "01000000000", "recipientAddress", "테스트 배송지"));
    var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    var scheduler = Executors.newScheduledThreadPool(50);
    List<ScheduledFuture<Result>> requests = new ArrayList<>();
    List<Result> results = new ArrayList<>();
    long start = System.nanoTime();
    try {
      for (int i = 0; i < 50; i++) {
        final int index = i;
        String key = UUID.randomUUID().toString();
        var request = HttpRequest.newBuilder(URI.create(base + "/v2/orders/burst/prepare"))
            .timeout(Duration.ofSeconds(30)).header("Content-Type", "application/json")
            .header("Cookie", actors.get(index).path("cookie").asText())
            .header("Idempotency-Key", key).POST(HttpRequest.BodyPublishers.ofString(payload)).build();
        requests.add(scheduler.schedule(() -> {
          long dispatched = System.nanoTime();
          var response = http.send(request, HttpResponse.BodyHandlers.ofString());
          JsonNode body = mapper.readTree(response.body());
          return new Result(index, body.path("data").path("requestId").asText(), response.statusCode(),
              TimeUnit.NANOSECONDS.toMillis(dispatched - start),
              TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - dispatched));
        }, (long) i * seconds * 1000 / 50, TimeUnit.MILLISECONDS));
      }
      for (Future<Result> pending : requests) results.add(pending.get(45, TimeUnit.SECONDS));
    } finally {
      scheduler.shutdownNow();
    }
    // 오류가 발생해도 인증 정보 없이 접수 상태와 지연 측정치를 남긴다.
    var directory = Path.of("build", "reports", "burst-load");
    Files.createDirectories(directory);
    List<String> report = new ArrayList<>(List.of("index,httpStatus,dispatchMs,latencyMs,requestId"));
    for (Result result : results) report.add(result.index() + "," + result.status() + ","
        + result.dispatchMs() + "," + result.latencyMs() + "," + result.requestId());
    Files.write(directory.resolve(seconds + "s-intake.csv"), report);
    for (Result result : results) {
      assertEquals(202, result.status(), "접수 실패 index=" + result.index());
      assertFalse(result.requestId().isBlank());
      assertTrue(result.dispatchMs() <= (long) result.index() * seconds * 1000 / 50 + 250,
          "부하 발생기가 목표 요청 속도를 지키지 못했습니다.");
    }
    Set<String> completed = new HashSet<>();
    Set<String> orderIds = new HashSet<>();
    List<String> completions = new ArrayList<>(List.of("requestId,status,orderId"));
    long deadline = System.nanoTime() + Duration.ofSeconds(180).toNanos();
    while (completed.size() < 50 && System.nanoTime() < deadline) {
      for (Result result : results) {
        if (completed.contains(result.requestId())) continue;
        var request = HttpRequest.newBuilder(URI.create(base + "/v2/orders/burst/prepare/queue/" + result.requestId()))
            .timeout(Duration.ofSeconds(10)).header("Cookie", actors.get(result.index()).path("cookie").asText()).GET().build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        JsonNode status = mapper.readTree(response.body()).path("data");
        assertNotEquals("FAILED", status.path("status").asText(), "주문 준비 실패 requestId=" + result.requestId());
        if ("SUCCEEDED".equals(status.path("status").asText())) {
          assertTrue(orderIds.add(status.path("orderId").asText()), "서로 다른 주문의 ID가 중복되었습니다.");
          assertFalse(status.path("orderId").asText().isBlank());
          completed.add(result.requestId());
          completions.add(result.requestId() + ",SUCCEEDED," + status.path("orderId").asText());
        }
      }
      if (completed.size() < 50) Thread.sleep(1000);
    }
    Files.write(directory.resolve(seconds + "s-completion.csv"), completions);
    assertEquals(50, completed.size(), "접수 성공과 별도로 FIFO 처리 완료를 검증합니다.");
    long[] latencies = results.stream().mapToLong(Result::latencyMs).sorted().toArray();
    System.out.printf("LIVE duration=%ds accepted=50 prepared=50 p95IntakeMs=%d drainMs=%d%n",
        seconds, latencies[47], TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
  }
}

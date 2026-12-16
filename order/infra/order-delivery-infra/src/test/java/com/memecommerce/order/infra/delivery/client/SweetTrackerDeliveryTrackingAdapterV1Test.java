package com.memecommerce.order.infra.delivery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.port.delivery.usecase.query.GetDeliveryTrackingQuery;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class SweetTrackerDeliveryTrackingAdapterV1Test {
  @Test
  void getTracking_mapsMockedSweetTrackerCompletedResponse() throws Exception {
    AtomicReference<String> queryRef = new AtomicReference<>();
    HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
    server.createContext(
        "/api/v1/trackingInfo",
        exchange -> {
          queryRef.set(exchange.getRequestURI().getQuery());
          byte[] body = "{\"complete\":true,\"level\":6}".getBytes(StandardCharsets.UTF_8);
          exchange.sendResponseHeaders(200, body.length);
          exchange.getResponseBody().write(body);
          exchange.close();
        });
    server.start();
    try {
      var adapter =
          new SweetTrackerDeliveryTrackingAdapterV1(
              HttpClient.newHttpClient(),
              JsonMapperFactory.defaultMapper(),
              "http://localhost:" + server.getAddress().getPort(),
              "test-api-key");

      var result = adapter.getTracking(new GetDeliveryTrackingQuery("04", "123456789012"));

      assertTrue(result.delivered());
      assertEquals("6", result.providerStatus());
      assertEquals("123456789012", result.trackingNumber());
      assertEquals("t_key=test-api-key&t_code=04&t_invoice=123456789012", queryRef.get());
    } finally {
      server.stop(0);
    }
  }

  @Test
  void getTracking_mapsIncompleteResponse_withoutTreatingItAsDeliveryCompletion() throws Exception {
    withServer(
        200,
        "{\"complete\":false,\"level\":5}",
        adapter -> {
          var result = adapter.getTracking(new GetDeliveryTrackingQuery("04", "123456789012"));
          assertFalse(result.delivered());
          assertEquals("5", result.providerStatus());
        });
  }

  @Test
  void getTracking_rejectsNonSuccessResponse() throws Exception {
    withServer(
        500,
        "{\"message\":\"temporary failure\"}",
        adapter ->
            assertThrows(
                OrderCustomException.class,
                () -> adapter.getTracking(new GetDeliveryTrackingQuery("04", "123456789012"))));
  }

  private static void withServer(int statusCode, String responseBody, AdapterTest test)
      throws Exception {
    HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
    server.createContext(
        "/api/v1/trackingInfo",
        exchange -> {
          byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
          exchange.sendResponseHeaders(statusCode, body.length);
          exchange.getResponseBody().write(body);
          exchange.close();
        });
    server.start();
    try {
      test.run(
          new SweetTrackerDeliveryTrackingAdapterV1(
              HttpClient.newHttpClient(),
              JsonMapperFactory.defaultMapper(),
              "http://localhost:" + server.getAddress().getPort(),
              "test-api-key"));
    } finally {
      server.stop(0);
    }
  }

  @FunctionalInterface
  private interface AdapterTest {
    void run(SweetTrackerDeliveryTrackingAdapterV1 adapter) throws Exception;
  }
}

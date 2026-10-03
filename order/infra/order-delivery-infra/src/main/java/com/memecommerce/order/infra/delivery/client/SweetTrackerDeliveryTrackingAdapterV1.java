package com.memecommerce.order.infra.delivery.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.delivery.outbound.DeliveryTrackingOutboundPort;
import com.memecommerce.order.port.delivery.usecase.query.GetDeliveryTrackingQuery;
import com.memecommerce.order.port.delivery.usecase.result.DeliveryTrackingResult;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/** 스윗트래커의 운송장 조회 REST API를 내부 배송 조회 포트로 변환한다. */
public class SweetTrackerDeliveryTrackingAdapterV1 implements DeliveryTrackingOutboundPort {
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
  private static final String TRACKING_PATH = "/api/v1/trackingInfo";

  private final HttpClient httpClient;
  private final ObjectMapper objectMapper;
  private final String baseUrl;
  private final String apiKey;

  public SweetTrackerDeliveryTrackingAdapterV1(
      HttpClient httpClient, ObjectMapper objectMapper, String baseUrl, String apiKey) {
    this.httpClient = httpClient;
    this.objectMapper = objectMapper;
    this.baseUrl = baseUrl;
    this.apiKey = apiKey;
  }

  @Override
  public DeliveryTrackingResult getTracking(GetDeliveryTrackingQuery query) {
    if (apiKey == null || apiKey.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    try {
      HttpRequest request =
          HttpRequest.newBuilder(URI.create(buildUri(query)))
              .timeout(Duration.ofSeconds(5))
              .GET()
              .build();
      HttpResponse<String> response =
          httpClient.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() < 200 || response.statusCode() >= 300) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }
      Map<String, Object> body = objectMapper.readValue(response.body(), MAP_TYPE);
      boolean delivered = Boolean.TRUE.equals(body.get("complete"));
      String providerStatus = String.valueOf(body.getOrDefault("level", "UNKNOWN"));
      return new DeliveryTrackingResult(
          query.getCarrierCode(), query.getTrackingNumber(), delivered, providerStatus);
    } catch (OrderCustomException exception) {
      throw exception;
    } catch (Exception exception) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private String buildUri(GetDeliveryTrackingQuery query) {
    return baseUrl
        + TRACKING_PATH
        + "?t_key="
        + encode(apiKey)
        + "&t_code="
        + encode(query.getCarrierCode())
        + "&t_invoice="
        + encode(query.getTrackingNumber());
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }
}

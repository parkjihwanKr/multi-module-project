package com.memecommerce.product.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.domain.service.ProductServiceV1;
import com.memecommerce.product.infra.factory.ProductServiceFactory;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GetSummarizedProductsHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final ProductServiceV1 productService = ProductServiceFactory.fromEnv();

  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build()
      .registerModule(new JavaTimeModule());
  private static Method GET_COVER_IMAGE_KEY;

  static {
    long t0 = System.nanoTime();
    try {
      // 0) 런타임 기본 워밍(JIT/TLS 등 가벼운 준비)
      WarmupCore.base();

      // 1) DynamoDB 제품 테이블만 가볍게 워밍 (PK 위주)
      String productsTable = System.getenv().getOrDefault("PRODUCTS_TABLE", "memecommerce-products");
      if (productsTable != null && !productsTable.isBlank()) {
        // PK/SK 예열(필요한 키만; GSI는 별도 설정 불필요)
        WarmupDdb.warmup(
            AwsClients.DDB, productsTable, "id");
      }

      // 2) Jackson 경로 워밍(가벼운 직/역직렬화 1회)
      OM.valueToTree(java.util.Map.of("ping", "pong"));
      OM.readTree("{\"ping\":\"pong\"}");

      // 3) 썸네일 getter 리플렉션 캐시(매 아이템 getMethod 호출 방지)
      try {
        GET_COVER_IMAGE_KEY
            = Product.class.getMethod("getCoverImageKey");
        GET_COVER_IMAGE_KEY.setAccessible(true);
      } catch (NoSuchMethodException ignore) {
        log.warn("해당 썸네일 필드는 아직 준비 중입니다.");
      }

      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.info("GetSummarizedProductsHandler init in {} ms (productsTable={})", ms, productsTable);
    } catch (Throwable th) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("GetSummarizedProductsHandler init issue ({} ms): {}", ms, th.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);
    String sub = extractSub(request);
    log.info("test sub");
    try {
      // 1. QueryStringParameter에 대한 검증
      Map<String, String> qsp = event.getQueryStringParameters();
      ProductPageQuery query = ProductPageQuery.from(qsp, sub);

      log.info("qsp : {}", GatewayHttpResponse.toJson(qsp));
      log.info("test sub");
      PageResult<Product> page = productService.getProductsPage(query);

      log.info("product page query : {}", GatewayHttpResponse.toJson(query));
      log.info("product page : {}", GatewayHttpResponse.toJson(page));
      // 응답 구성 (기존 로직 유지)
      ObjectNode resp = OM.createObjectNode();
      resp.put("ok", true);
      resp.put("hasMore", page.isHasMore());
      resp.put("nextCursor", page.getNextCursor());
      ArrayNode items = resp.putArray("items");
      List<Product> list = page.getItems();
      if (list != null) {
        for (Product p : list) {
          ObjectNode it = items.addObject();
          it.put("id", safeStr(p.getId()));
          it.put("name", safeStr(p.getName()));
          it.put("price",
              p.getPrice() == null ? null : p.getPrice());
          it.put("quantity",
              p.getQuantity() == null ? null : p.getQuantity());
          it.put("status", safeStr(p.getStatus()));
          it.put("description", safeStr(p.getDescription()));
          it.put("createdAt",
              p.getCreatedAt() == null ? null : p.getCreatedAt().toString());
          it.put("userSub", safeStr(p.getUserSub()));
          try {
            var m = p.getClass().getMethod("getCoverImageKey");
            Object v = m.invoke(p);
            if (v != null) it.put("coverImageKey", v.toString());
          } catch (Exception ignore) {
            log.warn("ignore test");
          }
        }
      }

      long ms = (System.nanoTime() - t0) / 1_000_000;
      String json = OM.writeValueAsString(resp);
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonOk(json)
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    } catch (IllegalStateException | IllegalArgumentException ie) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("bad-request : {}", ie.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(400, "BAD_REQUEST", ie.getMessage())
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    } catch (Exception e) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("server-error : {}", e.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(500, "SERVER_ERROR", e.getMessage())
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    }
  }

  private static String safeStr(Object v) {
    return v == null ? null : v.toString();
  }

  public static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null) return null;
    Object v = claims.get("sub");
    return v == null ? null : v.toString();
  }
}

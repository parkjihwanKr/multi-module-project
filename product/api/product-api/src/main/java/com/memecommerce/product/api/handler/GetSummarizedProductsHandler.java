package com.memecommerce.product.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductRequestDto;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.domain.service.ProductServiceV1;
import com.memecommerce.product.infra.factory.ProductServiceFactory;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GetSummarizedProductsHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final ProductServiceV1 productService = ProductServiceFactory.fromEnv();

  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build()
      .registerModule(new JavaTimeModule());

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);
    String sub = extractSub(request);

    try {
      String bodyStr = event.getBody();
      if (bodyStr == null || bodyStr.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(400, "BAD_REQUEST", "Empty body"));
      }

      // 1) DTO 파싱
      ProductRequestDto.GetListDto dto =
          OM.readValue(bodyStr, ProductRequestDto.GetListDto.class);

      // 2) DTO -> 도메인 쿼리(VO) 매핑 (mine이면 sub 주입)
      ProductPageQuery query = ProductApiConverter.toProductPageQuery(dto, sub);

      // 3) Service 호출 (Service에서 정규화/인덱스 선택/크기 clamp)
      PageResult<Product> page = productService.getProductsPage(query);

      // 4) 응답 JSON 구성 (문자열 직렬화로 jsonOk 오버로드 문제 방지)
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
          it.put("price", p.getPrice() == null ? null : p.getPrice());
          it.put("status", safeStr(p.getStatus()));
          // 목록용 핵심 필드 위주 (Repository에서 Projection으로 맞춰둠)
          it.put("createdAt", p.getCreatedAt() == null ? null : p.getCreatedAt().toString());
          it.put("userSub", safeStr(p.getUserSub()));
          // 썸네일 같은 요약 필드가 있다면
          try {
            // 게터 명은 실제 엔티티에 맞춰 조정
            var m = p.getClass().getMethod("getThumbnailUrl");
            Object v = m.invoke(p);
            if (v != null) it.put("thumbnailUrl", v.toString());
          } catch (Exception ignore) { /* 필드 없으면 무시 */ }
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

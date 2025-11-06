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
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.product.api.dto.ProductView;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.service.ProductServiceV1;
import com.memecommerce.product.infra.factory.ProductServiceFactory;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GetProductDetailsHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final ProductServiceV1 productService = ProductServiceFactory.fromEnv();
  private final UserServiceV1 userService = UserServiceFactory.fromEnv();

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
      // 1) productId 추출 (GET /v1/products/{id})
      String productId = Optional.ofNullable(event.getPathParameters())
          .map(m -> m.get("id"))
          .map(String::trim)
          .orElse("");
      if (productId.isEmpty()) {
        throw new IllegalArgumentException("productId를 전달 받지 못했습니다.");
      }

      // 2) 조회
      Product product = productService.findById(productId);

      // 3) 소유자 판정 + 닉네임
      boolean isOwner = sub != null && sub.equals(product.getUserSub());
      String ownerNickname = null;
      if (isOwner) {
        ownerNickname = Optional.ofNullable(userService.getNickname(product.getUserSub()))
            .filter(s -> !s.isBlank())
            .orElse("미지정");
      }

      // 4) ProductView로 1차 매핑
      ProductView view = isOwner
          ? ProductView.toView(
          product.getId(),
          product.getName(),
          product.getDescription(),
          toLong(product.getQuantity()),
          toLong(product.getPrice()),
          product.getStatus(),
          product.getCoverImageKey(),
          product.getImageKeyList(),
          product.getCreatedAt(),            // Instant
          product.getCertificates(),         // List<FileRef>
          product.getImageList()             // List<FileRef>
      )
          : ProductView.toViewByNotOwner(
              product.getId(),
              product.getName(),
              product.getDescription(),
              toLong(product.getQuantity()),
              toLong(product.getPrice()),
              product.getStatus(),
              product.getCoverImageKey(),
              product.getImageKeyList(),
              product.getCreatedAt()
          );

      // 5) 응답 JSON 구성 (FE 기대 스펙에 맞춰 보강)
      ObjectNode root = OM.createObjectNode();
      root.put("ok", true);

      // item = ProductView 직렬화
      ObjectNode item = OM.valueToTree(view);

      // (프런트 기대) updatedAt epochMillis 추가
      Instant updatedAt
          = Optional.ofNullable(product.getUpdatedAt()).orElse(product.getCreatedAt());
      item.put("updatedAt", updatedAt.toEpochMilli());

      // (프런트 기대) certificateKeyList 추가: certificates(FileRef)에서 key만 뽑기
      List<String> certKeyList = product.getCertificateKeyList();
      if (certKeyList != null && !certKeyList.isEmpty()
          || !product.getCertificates().isEmpty()) {
        ArrayNode certKeys = OM.createArrayNode();
        if (!certKeys.isEmpty()) item.set("certificateKeyList", certKeys);
      }

      root.set("item", item);

      // (부가 정보) 소유자이면 아래 필드 동봉
      if (isOwner) {
        root.put("isOwner", true);
        root.put("ownerNickname", ownerNickname);
      }

      long ms = (System.nanoTime() - t0) / 1_000_000;
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonOk(root.toString())
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));

    } catch (IllegalStateException | IllegalArgumentException ie) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("bad-request : {}", ie.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(400, "BAD_REQUEST", ie.getMessage())
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    } catch (NoSuchElementException nee) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("not-found : {}", nee.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(404, "NOT_FOUND", nee.getMessage())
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

  private static Long toLong(Number n) { return n == null ? null : n.longValue(); }

  public static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null) return null;
    Object v = claims.get("sub");
    return v == null ? null : v.toString();
  }
}

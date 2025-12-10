package com.memecommerce.product.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.port.service.ProductServiceV1;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GetSummarizedProductsHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final ProductServiceV1 productService = ProductPorts.productService();

  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build()
      .registerModule(new JavaTimeModule());

  private static Method GET_COVER_IMAGE_KEY;

  // ---------- static warmup ----------
  static {
    long t0 = System.nanoTime();
    try {
      WarmupCore.base();
      Objects.requireNonNull(productService);

      // DDB 테이블 가벼운 워밍
      String productsTable = System.getenv().getOrDefault("PRODUCTS_TABLE", "memecommerce-products");
      if (productsTable != null && !productsTable.isBlank()) {
        WarmupDdb.warmup(AwsClients.DDB, productsTable, "id");
      }

      // Jackson 경로 워밍
      OM.valueToTree(Map.of("ping","pong"));
      OM.readTree("{\"ping\":\"pong\"}");
      OM.writeValueAsString(Map.of("ok", true));

      // 커버 키 리플렉션 캐시
      try {
        GET_COVER_IMAGE_KEY = Product.class.getMethod("getCoverImageKey");
        GET_COVER_IMAGE_KEY.setAccessible(true);
      } catch (NoSuchMethodException ignore) {
        log.warn("getCoverImageKey 미존재: 썸네일 필드 준비 필요");
      }

      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.info("GetSummarizedProductsHandler static warmup OK ({} ms, table={})", ms, productsTable);
    } catch (Throwable th) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("GetSummarizedProductsHandler static warmup FAILED ({} ms): {}", ms, th.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);
    String sub = extractSub(request);
    try {
      Map<String, String> qsp = event.getQueryStringParameters();
      ProductPageQuery query = ProductPageQuery.from(qsp, sub);
      PageResult<Product> page = productService.getProductsPage(query);

      var resp = OM.createObjectNode();
      resp.put("ok", true);
      resp.put("hasMore", page.isHasMore());
      resp.put("nextCursor", page.getNextCursor());
      var items = resp.putArray("items");

      List<Product> list = page.getItems();
      if (list != null) {
        for (Product p : list) {
          var it = items.addObject();
          it.put("id", safeStr(p.getId()));
          it.put("name", safeStr(p.getName()));
          it.put("price", p.getPrice() == null ? null : p.getPrice());
          it.put("quantity", p.getQuantity() == null ? null : p.getQuantity());
          it.put("status", safeStr(p.getStatus()));
          it.put("description", safeStr(p.getDescription()));
          it.put("createdAt", p.getCreatedAt() == null ? null : p.getCreatedAt().toString());
          it.put("userSub", safeStr(p.getUserSub()));
          try {
            Object v = GET_COVER_IMAGE_KEY == null ? null : GET_COVER_IMAGE_KEY.invoke(p);
            if (v != null) it.put("coverImageKey", v.toString());
          } catch (Exception ignore) {
            log.debug("cover invoke ignore: {}", ignore.toString());
          }
        }
      }
      return ApiSuccessResponses.ok(resp, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0);
    } catch (ProductCustomException ce) {
      String errorCode = ce.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode), errorCode, ce.getMessage(), t0);
    } catch (NoSuchElementException nee) {
      return ApiErrorResponses.notFound("NOT_FOUND", nee.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER_ERROR", e.getMessage(), t0);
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

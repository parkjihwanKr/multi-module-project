package com.memecommerce.product.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.port.service.UserServiceV1;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GetProductDetailsHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final ProductServiceV1 productService = ProductPorts.productService();
  private static final UserServiceV1 userService = UserPorts.userService();

  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build()
      .registerModule(new JavaTimeModule());

  static {
    long t0 = System.nanoTime();
    try {
      WarmupCore.base();
      Objects.requireNonNull(productService);
      Objects.requireNonNull(userService);

      OM.writerFor(ProductView.class);
      OM.writerFor(List.class);
      OM.readTree("{\"ping\":\"pong\"}");
      OM.writeValueAsString(Map.of("ok", true));

      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.info("GetProductDetailsHandler static warmup OK ({} ms)", ms);
    } catch (Throwable th) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("GetProductDetailsHandler static warmup FAILED ({} ms): {}", ms, th.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);
    String sub = extractSub(request);

    try {
      String productId = Optional.ofNullable(event.getPathParameters())
          .map(m -> m.get("id")).map(String::trim).orElse("");
      if (productId.isEmpty())
        throw new IllegalArgumentException("productId를 전달 받지 못했습니다.");

      Product product = productService.findById(productId);

      boolean isOwner = sub != null && sub.equals(product.getUserSub());
      String ownerNickname = null;
      if (isOwner) {
        ownerNickname = Optional.ofNullable(userService.getNickname(product.getUserSub()))
            .filter(s -> !s.isBlank())
            .orElse("미지정");
      }

      ProductView view = isOwner
          ? ProductView.toView(
          product.getId(), product.getName(), product.getDescription(),
          product.getOwnerNickname(), toLong(product.getQuantity()),
          product.getPrice(), product.getStatus(), product.getCoverImageKey(),
          product.getImageKeyList(), product.getCreatedAt(),
          product.getCertificates(), product.getImageList(), product.isCertVisibility())
          : ProductView.toViewByNotOwner(
              product.getId(), product.getName(), product.getDescription(),
              toLong(product.getQuantity()), product.getPrice(),
              product.getStatus(), product.getCoverImageKey(), product.getImageKeyList(),
              product.getCreatedAt());

      var resp = OM.createObjectNode();
      resp.put("ok", true);
      ObjectNode item = OM.convertValue(view, ObjectNode.class);

      Instant updatedAt
          = Optional.ofNullable(product.getUpdatedAt()).orElse(product.getCreatedAt());
      item.put("updatedAt", updatedAt.toEpochMilli());
      // certificateKeyList는 엔티티 측에서 이미 보유: 필요 시 그대로 노출
      if (product.getCertificateKeyList() != null
          && !product.getCertificateKeyList().isEmpty()) {
        item.set("certificateKeyList", OM.valueToTree(product.getCertificateKeyList()));
      }
      resp.set("item", item);
      if (isOwner) {
        resp.put("isOwner", true);
        resp.put("ownerNickname", ownerNickname);
      }
      log.info("resp : {}",resp);
      return ApiSuccessResponses.ok(resp, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0);
    } catch (ProductCustomException | UserCustomException ce) {
      String errorCode = ce.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode), errorCode, ce.getMessage(), t0);
    } catch (NoSuchElementException nee) {
      return ApiErrorResponses.notFound("NOT_FOUND", nee.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER_ERROR", e.getMessage(), t0);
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

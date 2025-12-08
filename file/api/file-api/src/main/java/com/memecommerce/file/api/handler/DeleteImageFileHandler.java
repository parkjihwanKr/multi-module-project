package com.memecommerce.file.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.factory.PresignServiceFactory;
import com.memecommerce.common.api.service.PresignServiceV1;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.file.domain.service.FileServiceV1;
import com.memecommerce.file.infra.factory.FileServiceFactory;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.product.infra.factory.ProductServiceFactory;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import java.time.Duration;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DeleteImageFileHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final UserServiceV1 userService
      = UserServiceFactory.fromEnv();
  private static final PresignServiceV1 presignService
      = PresignServiceFactory.fromEnv();
  private static final FileServiceV1 fileService
      = FileServiceFactory.fromEnv();
  private static final ProductServiceV1 productService = ProductPorts.productService();

  // JavaTimeModule 확인
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build().registerModule(new JavaTimeModule());

  static {
    try {
      WarmupCore.base();
      String usersTable = System.getenv().getOrDefault("USERS_TABLE", "memecommerce-users");
      if (usersTable != null && !usersTable.isBlank()) {
        WarmupDdb.warmup(AwsClients.DDB, usersTable, "sub");
      }
      String filesTable = System.getenv().getOrDefault(
          "FILES_TABLE", "memecommerce-files");
      if (filesTable != null && !filesTable.isBlank()) {
        WarmupDdb.warmup(AwsClients.DDB, filesTable, "sub", "fileId");
      }
      String productsTable = System.getenv().getOrDefault(
          "PRORUCTS_TABLE", "memecommerce-products");
      if (productsTable != null && !productsTable.isBlank()) {
        WarmupDdb.warmup(AwsClients.DDB, productsTable, "id");
      }

      OM.writeValueAsString(Map.of("ok", true)); // JIT 예열
      log.info("DeleteFileHandler primed: usersTable={}", usersTable);
      log.info("DeleteFileHandler primed: filesTable={}", filesTable);
      log.info("DeleteFileHandler primed: productsTable={}", productsTable);
    } catch (Throwable t) {
      log.warn("DeleteFileHandler priming failed: {}", t.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context ctx) {
    long t0 = System.nanoTime();
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);
    try {
      String sub = extractSub(req);
      if(sub == null || sub.isBlank()){
        log.error("no sub");
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(401, "UNAUTHORIZED", "no sub"));
      }

      JsonNode root = OM.readTree(event.getBody());
      JsonNode filesNode = root.path("files");
      if (!filesNode.isArray() || filesNode.isEmpty()) {
        return GatewayResponsesV2.toGateway(GatewayHttpResponse.jsonError(400, "BAD_REQUEST", "files required"));
      }
      if (filesNode.size() > 3) {
        return GatewayResponsesV2.toGateway(GatewayHttpResponse.jsonError(400, "BAD_REQUEST", "max 3 files"));
      }

      String pubId = userService.getPubId(sub);
      presignService.presignDeleteObject(null, Duration.ofMinutes(3));
      ObjectNode payload = OM.createObjectNode();
      payload.put("ok", true);
      payload.put("sub", sub);
      payload.put("presigned", "test");

      return ApiSuccessResponses.ok(payload, t0, ctx.getAwsRequestId());
    } catch (IllegalArgumentException | NullPointerException e) {
      log.warn("bad request: {}", e.toString());
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), t0);
    } catch (RuntimeException re) {
      // 인증/권한성 오류가 여기로 들어오는 케이스 방지용
      log.warn("runtime: {}", re.toString());
      return ApiErrorResponses.forbidden("UNAUTHORIZED", re.getMessage(), t0);
    } catch (Exception e) {
      log.warn("presign error: {}", e.toString());
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }

  private static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null || claims.isEmpty()) {
      log.info("claims is null or isEmpty");
      return null;
    }
    Object v = claims.get("sub");
    return v == null ? null : v.toString();
  }
}

package com.memecommerce.file.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.dto.PresignResponseDto;
import com.memecommerce.common.api.factory.PresignServiceFactory;
import com.memecommerce.common.api.service.PresignServiceV1;
import com.memecommerce.common.api.strategy.KeyStrategy;
import com.memecommerce.common.api.utils.ProductKeyUtil;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import java.time.Duration;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/*PreSigned Url Post 요청 Handler*/
@Slf4j
public class UploadsPresignHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final UserServiceV1 userService
      = UserServiceFactory.fromEnv();
  private static final PresignServiceV1 presignService
      = PresignServiceFactory.fromEnv();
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
      OM.writeValueAsString(Map.of("ok", true)); // JIT 예열
      log.info("UploadsPresignHandler primed: usersTable={}", usersTable);
    } catch (Throwable t) {
      log.warn("UploadsPresignHandler priming failed: {}", t.toString());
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
      log.info("filesNode : {}", GatewayHttpResponse.toJson(filesNode));
      if (!filesNode.isArray() || filesNode.isEmpty()) {
        return GatewayResponsesV2.toGateway(GatewayHttpResponse.jsonError(400, "BAD_REQUEST", "files required"));
      }
      if (filesNode.size() > 3) {
        return GatewayResponsesV2.toGateway(GatewayHttpResponse.jsonError(400, "BAD_REQUEST", "max 3 files"));
      }

      String nickname = userService.getNickname(sub);

      ArrayNode presignedArr = OM.createArrayNode();
      for (int i = 0; i < filesNode.size(); i++) {
        JsonNode node = filesNode.get(i);
        String filename = node.path("filename")
            .asText("");
        String mime = node.path("mimeType")
            .asText("application/octet-stream");
        long size = node.path("size").asLong(0L);
        // input string -> 그대로 반환
        // input number -> "role-doc" 반환
        String type = node.path("type")
            .asText("role-doc");
        String productName = node.path("productName")
            .asText("");

        if (filename.isBlank() || size <= 0) {
          return GatewayResponsesV2.toGateway(GatewayHttpResponse.jsonError(400, "BAD_REQUEST", "invalid file meta"));
        }

        String key;
        switch (type) {
          case "product-image" -> {
            // images/ 폴더 분리 원하면 "images" 세그먼트 추가
            key = ProductKeyUtil.productKey(nickname, productName, filename, "images");
          }
          case "product-cert" -> {
            key = ProductKeyUtil.productKey(nickname, productName, filename, "certs");
          }
          case "role-doc" -> {
            KeyStrategy keyStrategy
                = KeyStrategy.defaultFor("role-doc", null);
            key = keyStrategy.keyFor(nickname, filename);
          }
          default -> throw new IllegalArgumentException("Unsupported upload type: " + type);
        }

        PresignResponseDto presignResponse
            = presignService.presignPutObject(
                key, mime, Duration.ofMinutes(3));

        ObjectNode j = OM.createObjectNode();
        j.put("key", presignResponse.getKey());
        j.put("url", presignResponse.getUrl());
        j.set("headers", OM.valueToTree(presignResponse.getHeaders()));
        presignedArr.add(j);
      }

      // 응답 (이제 url은 실제 presigned URL)
      ObjectNode body = OM.createObjectNode();
      body.put("ok", true);
      body.put("sub", sub);
      body.put("nickname", nickname);
      body.set("presigned", presignedArr);

      long ms = (System.nanoTime() - t0) / 1_000_000;
      return GatewayResponsesV2.toGateway(
          new GatewayHttpResponse(200, Map.of(
              "Content-Type", "application/json; charset=utf-8",
              "Access-Control-Allow-Origin", System.getenv().getOrDefault("CORS_ORIGIN", "https://dev.baegobiseu.com"),
              "Access-Control-Allow-Methods", "POST, OPTIONS",
              "Access-Control-Allow-Headers", "Content-Type, Authorization",
              "Server-Timing", "total;dur=" + ms,
              "Timing-Allow-Origin", "*"
          ), OM.writeValueAsString(body)));
    } catch (IllegalArgumentException | NullPointerException e) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("exception log : {}", e.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
                  400, "BAD_REQUEST", e.getMessage())
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    } catch (RuntimeException re) {
      log.warn("exception log : {}", re.toString());
      long ms = (System.nanoTime() - t0) / 1_000_000;
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
                  401, "UNAUTHORIZED", re.getMessage())
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    } catch (JsonProcessingException jpe) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("bad request (json): {}", jpe.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(400, "BAD_REQUEST", "invalid json or fields")
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    } catch (Exception e) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("presign error: {}", e.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
                  500, "SERVER-ERROR", e.getMessage())
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    }
  }

  private static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null || claims.isEmpty()) {
      log.info("claims is null or isEmpty");
      return null;
    }
    Object v = claims.get("sub");
    log.info("claims : {}", GatewayHttpResponse.toJson(claims));
    return v == null ? null : v.toString();
  }
}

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
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.dto.PresignResponseDto;
import com.memecommerce.common.api.factory.PresignServiceFactory;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.service.PresignServiceV1;
import com.memecommerce.common.api.strategy.KeyStrategy;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.port.service.UserServiceV1;
import java.time.Duration;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UploadsPresignHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final UserServiceV1 userService
      = UserPorts.userService();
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
      // 1) 사용자 검증
      String sub = extractSub(req);
      if(sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden("UNAUTHORIZED", "권한이 없습니다.", t0);

      // 2) event에서 files 추출 후, 로직 추가
      JsonNode root = OM.readTree(event.getBody());
      JsonNode filesNode = root.path("files");
      if (!filesNode.isArray() || filesNode.isEmpty())
        return ApiErrorResponses.badRequest("BAD-REQUEST", "파일은 최소 한 개 필요합니다.", t0);
      if (filesNode.size() > 3)
        return ApiErrorResponses.badRequest("BAD_REQUEST", "파일은 최대 3개까지 허용됩니다.", t0);

      // pubId 추가
      String pubId = userService.getPubId(sub);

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

        if (filename.isBlank() || size <= 0)
          return ApiErrorResponses.badRequest("BAD_REQUEST", "file meta 형식에 맞지 않습니다.", t0);

        // 이전, 현재 타입 product_image, product_images 모두 허용
        KeyStrategy strategy = switch (type) {
          case FileConstant.PRODUCT_IMAGE, FileConstant.PRODUCT_IMAGES
              -> KeyStrategy.defaultFor(FileConstant.PRODUCT_IMAGE, productName);
          case FileConstant.PRODUCT_CERT, FileConstant.PRODUCT_CERTIFICATES
              -> KeyStrategy.defaultFor(FileConstant.PRODUCT_CERT, productName);
          case FileConstant.ROLE_DOC -> KeyStrategy.defaultFor(FileConstant.ROLE_DOC, null);
          default ->
              throw new FileCustomException(FileExceptionCode.UNSUPPORTED_TYPE);
        };
        String key = strategy.keyFor(pubId, filename);
        PresignResponseDto presignResponse = presignService.presignPutObject(
            key, mime, Duration.ofMinutes(3));

        ObjectNode j = OM.createObjectNode();
        j.put("key", presignResponse.getKey());
        j.put("url", presignResponse.getUrl());
        j.set("headers", OM.valueToTree(presignResponse.getHeaders()));
        presignedArr.add(j);
      }

      ObjectNode payload = OM.createObjectNode();
      payload.put("statusCode", 200);
      payload.put("ok", true);
      payload.set("data", presignedArr);

      return ApiSuccessResponses.ok(payload, t0, ctx.getAwsRequestId());
    } catch (FileCustomException | UserCustomException ce) {
      String errorCode = ce.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode), errorCode, ce.getMessage(), t0);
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

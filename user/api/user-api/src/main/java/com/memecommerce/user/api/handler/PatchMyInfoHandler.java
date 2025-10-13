package com.memecommerce.user.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.user.api.dto.UserRequestDto.UpdateOneDto;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@Slf4j
public class PatchMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final UserServiceV1 userService = UserServiceFactory.fromEnv();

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
      log.info("UpdateMyInfoHandler primed: usersTable={}", usersTable);
    } catch (Throwable t) {
      log.warn("UpdateMyInfoHandler priming failed: {}", t.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    try {
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      // 1) 인증/클레임
      String sub = extractSub(req);
      log.info("sub : {}", sub);
      if (sub == null || sub.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(401, "UNAUTHORIZED", "Missing or invalid token"));
      }

      // 2) 메서드/헤더 검증(선택)
      String method = event.getRequestContext() != null
          ? event.getRequestContext().getHttp().getMethod() : null;
      // 2-1 Preflight 처리
      if ("OPTIONS".equalsIgnoreCase(req.method())) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.noContentWithCreds());
      }
      if (method != null && !method.equalsIgnoreCase("PATCH")) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                405, "METHOD_NOT_ALLOWED", "Use PUT or PATCH"));
      }

      // 3) 요청 바디 파싱
      String bodyStr = event.getBody();
      if (bodyStr == null || bodyStr.isBlank()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(400, "BAD_REQUEST", "Empty body"));
      }

      UpdateOneDto patchMyInfo;
      try {
        patchMyInfo = OM.readValue(bodyStr, UpdateOneDto.class);
      } catch (Exception parseEx) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(400, "BAD_REQUEST", "Invalid JSON body"));
      }

      // 4) 필드 화이트리스트/검증
      if (patchMyInfo.isNoOp()) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(400, "BAD_REQUEST", "No updatable fields"));
      }

      // 5) 업데이트 -> 해당 부분에 Fields 검증 & exist 관련 로직 존재
      User updated = null;
      try{
        updated = userService.patchMyInfo(sub, patchMyInfo.toUserView());
      }catch (ConditionalCheckFailedException e){
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                400, "BAD_REQUEST", e.getMessage()));
      }
      log.info(
          "updated (safe) sub={}, id(닉네임)={}, address?={}, phone?={}, ver=?{},"
              + " role={}, name={}",
          updated.getSub(), updated.getId(),
          updated.getAddress() != null, updated.getPhoneNumber() != null,
          updated.getVer() != null, updated.getRole().getAuthority(),
          updated.getName() != null);

      String currentPhoneNumber;
      if (updated.getPhoneNumber() == null || updated.getPhoneNumber().isBlank()) {
        log.info("초기 개인 정보 수정 시에는 전화 번호를 설정해야합니다.");
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(
                400, "BAD_REQUEST", "phoneNumber must not be blank"));
      }

      currentPhoneNumber = updated.getPhoneNumber();

      // 6) 응답(민감정보 최소화)
      // Map 자료구조는 fields마다의 null을 허용하지 않음
      // -> 이에 따른 null 확인 또한 디버깅도 힘듦.
      Map<String, Object> resp = Map.of(
          "ok", true,
          "user", Map.of(
              "sub",       nn(updated.getSub(), "user.sub"),
              "id",        maskGenericSafe(updated.getId()),
              "address",   maskGenericSafe(updated.getAddress()),
              "role",      nn(updated.getRole(), "user.role"),
              "updatedAt", nn(updated.getUpdatedAt(), "updatedAt"),
              "phoneNumber", maskPhoneSafe(currentPhoneNumber)
          )
      );
      log.info("resp : {}",resp);

      String json = OM.writeValueAsString(resp);
      GatewayHttpResponse ok = GatewayHttpResponse.jsonOk(json);

      // 7) 타이밍 헤더
      long ms = (System.nanoTime() - t0) / 1_000_000;
      ok.headers().put("Server-Timing", "total;dur=" + ms);
      ok.headers().put("Timing-Allow-Origin", "*");

      return GatewayResponsesV2.toGateway(ok);
    } catch (Exception e) {
      log.error("PatchMyInfoHandler error : {}", e.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(500, "SERVER_ERROR", e.getMessage()));
    }
  }

  private static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null) return null;
    Object v = claims.get("sub");
    return v == null ? null : v.toString();
  }

  private static String maskPhone(String p) {
    if (p == null || p.isBlank()) return null;
    // 010-1234-5678, 01012345678 모두 대응
    String digits = p.replaceAll("\\D", "");
    if (digits.length() < 7) return "***";                    // 너무 짧으면 통합 마스킹
    return digits.replaceAll("^(\\d{3})(\\d+)(\\d{4})$", "$1****$3");
  }

  private static String maskEmail(String e) {
    if (e == null || e.isBlank()) return null;
    int at = e.indexOf('@');
    if (at <= 1) return "***";
    String local = e.substring(0, at);
    String domain = e.substring(at);
    String head = local.substring(0, Math.min(2, local.length()));
    return head + "***" + domain;
  }

  private static String maskGeneric(String s) {  // 닉네임/주소 등
    if (s == null) return null;
    if (s.isBlank()) return "***";
    int len = s.length();
    int keep = Math.min(3, Math.max(1, len / 3));
    if (len <= keep) return "***";
    return s.substring(0, keep) + "*".repeat(Math.max(3, len - keep));
  }

  static String maskGenericSafe(String s){
    return s == null ? null : maskGeneric(s);
  }
  static String maskPhoneSafe(String s){
    return s == null ? null : maskPhone(s);
  }
  static <T> T nn(T v, String name){
    return Objects.requireNonNull(v, name + " is null");
  }
}

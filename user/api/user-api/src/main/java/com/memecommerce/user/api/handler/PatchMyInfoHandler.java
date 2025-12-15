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
import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.ErrorCode;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.api.dto.UserRequestDto;
import com.memecommerce.user.api.dto.UserRequestDto.PatchOneDto;
import com.memecommerce.user.api.dto.UserView;
import com.memecommerce.user.api.utils.ExtractUtils;
import com.memecommerce.user.domain.converter.UserPatchSpec;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.port.service.UserServiceV1;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PatchMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final UserServiceV1 userService = UserPorts.userService();

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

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
      log.info("PatchMyInfoHandler primed: usersTable={}", usersTable);
    } catch (Throwable t) {
      log.warn("PatchMyInfoHandler priming failed: {}", t.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    try {
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      // 1) 메서드/헤더 검증(선택)
      String method = event.getRequestContext() != null
          ? event.getRequestContext().getHttp().getMethod() : null;
      // 1-1 Preflight 처리
      if ("OPTIONS".equalsIgnoreCase(req.method()))
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.noContentWithCreds());
      if (method != null && !method.equalsIgnoreCase("PATCH"))
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_ALLOWED_HTTP_METHOD.getErrorCode(),
            GlobalExceptionCode.NOT_ALLOWED_HTTP_METHOD.getMessage(), t0);

      // 2) 인증/클레임
      String sub = ExtractUtils.extractSub(req);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      // 3) 요청 바디 파싱
      UserRequestDto.PatchOneDto dto
          = OM.readValue(req.body(), PatchOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) 업데이트 -> 해당 부분에 Fields 검증 & exist 관련 로직 존재
      UserPatchSpec spec = UserApiConverter.toPatchSpec(
           dto.getName(), dto.getPhoneNumber(), dto.getNickname(), dto.getAddress());
      User updated = userService.patchMyInfo(sub, spec);

      // 5) 응답(민감정보 최소화)
      // Map 자료구조는 fields마다의 null을 허용하지 않음 -> 이에 따른 null 확인 또한 디버깅도 힘듦.
      UserView view = UserView.toView(
          updated.getName(), updated.getName(), updated.getPhoneNumber(),
          updated.getAddress(), updated.getUpdatedAt());
      StandardResponse<UserView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, event.getRequestContext().getRequestId());
    } catch (GlobalCustomException gce) {
      log.error("PatchMyInfoHandler error : {}", gce.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(gce.getHttpStatus(), gce.getErrorCode(), gce.getMessage()));
    } catch (UserCustomException ce) {
      String errorCode = ce.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode),
          errorCode, ce.getMessage(), t0);
    } catch (Exception e) {
      log.error("PatchMyInfoHandler error : {}", e.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(500, "SERVER_ERROR", e.getMessage()));
    }
  }

  private static String joinMessages(
      Set<ConstraintViolation<UserRequestDto.PatchOneDto>> v) {
    return v.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}

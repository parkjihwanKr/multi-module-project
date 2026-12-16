package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.api.dto.UserRequestDto;
import com.memecommerce.user.api.dto.UserRequestDto.PatchOneDto;
import com.memecommerce.user.contract.app.UserApplicationServiceV1;
import com.memecommerce.user.contract.usecase.response.PatchUserResponse;
import com.memecommerce.user.wiring.UserWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
/*
 * Lambda name : patch-my-info-adapters-${DeployEnv}
 * Route Path  : PATCH /v1/users/me
 */
public class PatchMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();

  private final UserApplicationServiceV1 applicationService;

  public PatchMyInfoHandler() {
    this(UserWiring.applicationService());
  }

  public PatchMyInfoHandler(UserApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      // 1) 메서드/헤더 검증(선택)
      String method =
          event.getRequestContext() != null
              ? event.getRequestContext().getHttp().getMethod()
              : null;
      if (method != null && !method.equalsIgnoreCase("PATCH"))
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_ALLOWED_HTTP_METHOD.getErrorCode(),
            GlobalExceptionCode.NOT_ALLOWED_HTTP_METHOD.getMessage(),
            startedAtNanos);

      // 2) 인증/클레임
      String sub = AuthClaims.extractSub(req);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      // 3) 요청 바디 파싱
      UserRequestDto.PatchOneDto dto = MAPPER.readValue(req.body(), PatchOneDto.class);
      if (dto == null) {
        return ApiErrorResponses.badRequest(
            ErrorCode.BAD_REQUEST.getCode(), "request body is required", startedAtNanos);
      }

      // 4) 업데이트 -> 해당 부분에 Fields 검증 & exist 관련 로직 존재
      // 마스킹을 Result 안에서 처리
      PatchUserResponse response =
          applicationService.patch(UserApiConverter.toPatchRequest(sub, dto));

      // 5) 응답(민감정보 최소화)
      StandardResponse<PatchUserResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, event.getRequestContext().getRequestId());
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          "INVALID-JSON", "요청 본문이 올바른 JSON 형식이 아닙니다.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      log.warn("PatchMyInfoHandler invalid request : {}", exception.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}

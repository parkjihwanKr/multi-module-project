package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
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
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

@Slf4j
/*
 * Lambda name : patch-my-info-adapters-${DeployEnv}
 * Route Path  : PATCH /v1/users/me
 */
public class PatchMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private final UserApplicationServiceV1 userApplicationService;

  public PatchMyInfoHandler() {
    this(UserWiring.applicationService(FileExportWiring.outboundPort()));
  }

  public PatchMyInfoHandler(UserApplicationServiceV1 userApplicationService){
    this.userApplicationService = userApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    try {
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      // 1) 메서드/헤더 검증(선택)
      String method = event.getRequestContext() != null
          ? event.getRequestContext().getHttp().getMethod() : null;
      if (method != null && !method.equalsIgnoreCase("PATCH"))
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_ALLOWED_HTTP_METHOD.getErrorCode(),
            GlobalExceptionCode.NOT_ALLOWED_HTTP_METHOD.getMessage(), t0);

      // 2) 인증/클레임
      String sub = AuthClaims.extractSub(req);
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
      // 마스킹을 Result 안에서 처리
      PatchUserResponse response
          = userApplicationService.patch(UserApiConverter.toPatchRequest(sub, dto));

      // 5) 응답(민감정보 최소화)
      StandardResponse<PatchUserResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, event.getRequestContext().getRequestId());
    } catch (IllegalArgumentException e) {
      log.warn("PatchMyInfoHandler invalid request : {}", e.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (BusinessException e) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(e.getErrorCode()),
          e.getErrorCode(), e.getMessage(), t0);
    } catch (Exception e) {
      log.error("PatchMyInfoHandler error : {}", e.toString());
      return ApiErrorResponses.badRequest("SERVER-ERROR", e.getMessage(), t0);
    }
  }
}


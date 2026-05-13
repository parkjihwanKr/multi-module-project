package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.api.dto.UserRequestDto;
import com.memecommerce.user.api.dto.UserRequestDto.PatchOneDto;
import com.memecommerce.user.port.app.UserApplicationServiceV1;
import com.memecommerce.user.port.usecase.general.response.PatchUserResponse;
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

  private final UserApplicationServiceV1 userApplicationService;

  public PatchMyInfoHandler(){
    this(PlatformWiring.userApplicationService());
  }

  public PatchMyInfoHandler(UserApplicationServiceV1 userApplicationService){
    this.userApplicationService = userApplicationService;
  }
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  // JavaTimeModule ?占쎈줉 ?占쎌씤
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    try {
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      // 1) 硫붿꽌???占쎈뜑 寃占??占쏀깮)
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

      // 2) ?占쎌쬆/?占쎈젅??
      String sub = AuthClaims.extractSub(req);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      // 3) ?占쎌껌 諛붾뵒 ?占쎌떛
      UserRequestDto.PatchOneDto dto
          = OM.readValue(req.body(), PatchOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) ?占쎈뜲?占쏀듃 -> ?占쎈떦 遺遺꾩뿉 Fields 寃占?& exist 愿??濡쒖쭅 議댁옱
      // 留덉뒪?占쎌쓣 Result ?占쎌뿉??泥섎━
      PatchUserResponse response
          = userApplicationService.patch(UserApiConverter.toPatchRequest(sub, dto));

      // 5) ?占쎈떟(誘쇨컧?占쎈낫 理쒖냼??
      StandardResponse<PatchUserResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, event.getRequestContext().getRequestId());
    } catch (IllegalArgumentException e) {
      log.warn("PatchMyInfoHandler invalid request : {}", e.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (GlobalCustomException gce) {
      log.error("PatchMyInfoHandler error : {}", gce.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(gce.getHttpStatus(), gce.getErrorCode(), gce.getMessage()));
    } catch (Exception e) {
      log.error("PatchMyInfoHandler error : {}", e.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(500, "SERVER_ERROR", e.getMessage()));
    }
  }
}


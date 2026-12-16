package com.memecommerce.post.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.post.api.converter.PostApiConverter;
import com.memecommerce.post.api.dto.PostRequestDto;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.usecase.response.PatchPostResponse;
import com.memecommerce.post.wiring.PostWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;

/*
 * Lambda Func name : patch-post-adapters
 * Route Path : PATCH /v1/posts/{id}
 */
public class PatchPostHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PostApplicationServiceV1 applicationService;
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public PatchPostHandler() {
    this(PostWiring.applicationService());
  }

  public PatchPostHandler(PostApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      // 1) API Gateway 요청 어댑터 생성
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      // 3) 사용자 권한과 게시글 식별자 추출
      String role = AuthClaims.extractRole(httpRequest);
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 4) 요청 바디를 Patch DTO로 역직렬화
      PostRequestDto.PatchOneDto dto =
          MAPPER.readValue(httpRequest.body(), PostRequestDto.PatchOneDto.class);

      // 5) Patch 요청 DTO 검증
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);
      }

      // 6) API DTO를 Application 요청 객체로 변환 후 게시글 수정 처리
      PatchPostResponse response =
          applicationService.patch(PostApiConverter.toPatchRequest(sub, role, id, dto));

      // 7) 표준 응답으로 감싸서 성공 응답 반환
      StandardResponse<PatchPostResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, event.getRequestContext().getRequestId());
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          "INVALID-JSON", "요청 본문이 올바른 JSON 형식이 아닙니다.", startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "error", startedAtNanos);
    }
  }
}

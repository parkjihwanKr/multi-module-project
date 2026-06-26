package com.memecommerce.post.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.post.api.converter.PostApiConverter;
import com.memecommerce.post.api.dto.PostRequestDto;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.usecase.response.CreatePostResponse;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

public class CreatePostHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PostApplicationServiceV1 postApplicationService;

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public CreatePostHandler() {
    this(PlatformWiring.postApplicationService());
  }

  public CreatePostHandler(PostApplicationServiceV1 postApplicationService) {
    this.postApplicationService = postApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 요청 처리 시간을 측정하기 위한 시작 시각 기록
    long t0 = System.nanoTime();

    // 2) API Gateway V2 이벤트를 공통 HTTP 요청 어댑터로 변환
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 3) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      String role = AuthClaims.extractRole(httpRequest);

      // 4) 요청 Body를 게시글 생성 DTO로 역직렬화
      PostRequestDto.CreateOneDto dto =
          OM.readValue(httpRequest.body(), PostRequestDto.CreateOneDto.class);

      // 5) 게시글 생성 DTO의 요청 값이 유효한지 검증
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            t0);
      }

      // 6) 인증 사용자 정보와 DTO를 app 계층 요청 객체로 변환 후 게시글 생성
      CreatePostResponse response = postApplicationService.create(
          PostApiConverter.toCreateRequest(sub, role, dto));

      // 7) 생성 결과를 표준 응답으로 감싸서 성공 응답 반환
      StandardResponse<CreatePostResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, t0, event.getRequestContext().getRequestId());
    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(), be.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "에러", t0);
    }
  }
}
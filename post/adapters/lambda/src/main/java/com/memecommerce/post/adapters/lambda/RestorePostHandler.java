package com.memecommerce.post.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.post.api.converter.PostApiConverter;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

public class RestorePostHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final PostApplicationServiceV1 postApplicationService;

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public RestorePostHandler() {
    this(PlatformWiring.postApplicationService());
  }

  public RestorePostHandler(PostApplicationServiceV1 postApplicationService) {
    this.postApplicationService = postApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 요청 처리 시간을 측정하기 위한 시작 시각 기록
    long t0 = System.nanoTime();

    // 2) API Gateway V2 이벤트를 공통 HTTP 요청 어댑터로 변환
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 3) 인증 Claims에서 게시글 생성 사용자 식별자 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            "UNAUTHORIZED", "게시글 생성 권한이 없습니다.", t0);

      // 4) Route Path id 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest,"id");

      // 5) SoftDelete/Restore 요청 - softDelete -> true / Restore -> false
      postApplicationService.softDeleteOrRestore(
          PostApiConverter.toSoftDeleteOrRestorePostRequest(id, sub, false));

      // 6) 생성 결과를 표준 응답으로 감싸서 성공 응답 반환
      return ApiSuccessResponses.ok(
          "게시글 삭제를 취소하셨습니다.", t0, event.getRequestContext().getRequestId());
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
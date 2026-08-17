package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.response.GetEmojiPackResponse;
import com.memecommerce.emoji.wiring.EmojiWiring;
import com.memecommerce.emotion.api.converter.EmojiApiConverter;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : "get-emojis-adapters"
// Route Path : GET /v1/emojis/{id}
@Slf4j
public class GetEmojiPackHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final EmojiApplicationServiceV1 emojiApplicationService;

  public GetEmojiPackHandler() {
    this(EmojiWiring.applicationService());
  }

  public GetEmojiPackHandler(EmojiApplicationServiceV1 emojiApplicationService) {
    this.emojiApplicationService = Objects.requireNonNull(emojiApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.
    long t0 = System.nanoTime();

    // 2) API Gateway 요청을 공통 요청 어댑터로 변환한다.
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 3) Route Path에서 조회 대상 Emoji ID를 추출한다.
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);
      String role = AuthClaims.extractRole(httpRequest);

      // 4) Emoji 단건 조회를 ApplicationService에 위임한다.
      GetEmojiPackResponse emojiResponse
          = emojiApplicationService.get(EmojiApiConverter.toGetRequest(id, sub, role));

      // 5) Emoji 조회 결과를 표준 응답으로 감싸 반환한다.
      StandardResponse<GetEmojiPackResponse> payload = StandardResponse.ok(emojiResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    } catch (Exception e) {
      log.error("GetEmojiPackHandler unexpected failure", e);
      // 6) Emoji 조회 처리 중 발생한 예외를 BadRequest 응답으로 변환한다.
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "Emoji 조회 처리 중 오류가 발생했습니다.", t0);
    }
  }
}

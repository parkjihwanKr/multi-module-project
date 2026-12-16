package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.emoji.port.app.GetEmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.response.GetEmojiPackResponse;
import com.memecommerce.emoji.wiring.EmojiQueryWiring;
import com.memecommerce.emotion.api.converter.EmojiQueryApiConverter;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

// Lambda Func name : "get-emojis-adapters"
// Route Path : GET /v1/emojis/{id}
public class GetEmojiPackHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final GetEmojiApplicationServiceV1 applicationService;

  public GetEmojiPackHandler() {
    this(EmojiQueryWiring.applicationService());
  }

  public GetEmojiPackHandler(GetEmojiApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.
    long startedAtNanos = System.nanoTime();
    try {
      // 2) API Gateway 요청을 공통 요청 어댑터로 변환한다.
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 3) Route Path에서 조회 대상 Emoji ID를 추출한다.
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      String role = AuthClaims.extractRole(httpRequest);

      // 4) Emoji 단건 조회를 ApplicationService에 위임한다.
      GetEmojiPackResponse emojiResponse =
          applicationService.get(EmojiQueryApiConverter.toGetRequest(id, sub, role));

      // 5) Emoji 조회 결과를 표준 응답으로 감싸 반환한다.
      StandardResponse<GetEmojiPackResponse> payload = StandardResponse.ok(emojiResponse);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD-REQUEST", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}

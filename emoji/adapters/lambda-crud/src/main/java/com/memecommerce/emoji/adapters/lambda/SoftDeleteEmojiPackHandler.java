package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.wiring.EmojiWiring;
import com.memecommerce.emotion.api.converter.EmojiApiConverter;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

// Lambda Func Name : "soft-delete-emojis-adapters"
// Route Path : PATCH /v1/emojis/{id}/soft-delete
public class SoftDeleteEmojiPackHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final EmojiApplicationServiceV1 applicationService;

  public SoftDeleteEmojiPackHandler() {
    this(EmojiWiring.applicationService());
  }

  public SoftDeleteEmojiPackHandler(EmojiApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.
    long startedAtNanos = System.nanoTime();
    try {
      // 2) API Gateway 요청을 공통 요청 어댑터로 변환한다.
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 3) 인증 토큰에서 사용자 식별자 sub를 추출한다.
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      // 4) 요청 파라미터에서 SoftDelete 대상 Emoji ID를 추출한다.
      String emojiId = GatewayRequestParams.queryParamOrEmpty(httpRequest, "id");

      // 5) Emoji SoftDelete 요청 객체를 생성하고 ApplicationService에 처리를 위임한다.
      applicationService.softDelete(EmojiApiConverter.toSoftDeleteRequest(emojiId, sub, true));

      // 6) Emoji SoftDelete 성공 응답을 반환한다.
      return ApiSuccessResponses.noContents(
          startedAtNanos, (context == null ? null : context.getAwsRequestId()));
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

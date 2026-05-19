package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiPackResponse;
import com.memecommerce.emotion.api.converter.EmojiApiConverter;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;

// Lambda Func name : "approve-emojis-adapters"
// Route Path : PATCH /v1/emojis/{id}/approve
public class ApproveEmojiPackHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final EmojiApplicationServiceV1 emojiApplicationService;

  public ApproveEmojiPackHandler() {
    this(PlatformWiring.emojiApplicationService());
  }

  public ApproveEmojiPackHandler(EmojiApplicationServiceV1 emojiApplicationService) {
    this.emojiApplicationService = Objects.requireNonNull(emojiApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.
    long t0 = System.nanoTime();

    // 2) API Gateway 요청을 공통 요청 어댑터로 변환한다.
    var httpRequest = new ApiGwV2RequestAdapter(event);

    // 3) 인증 토큰에서 사용자 식별자 sub를 추출한다.
    String sub = AuthClaims.extractSub(httpRequest);

    try {
      // 4) Route Path에서 승인 대상 Emoji ID를 추출한다.
      String emojiId = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 5) Emoji 승인 요청 객체를 생성하고 ApplicationService에 처리를 위임한다.
      ApproveEmojiPackResponse approveEmojiPackResponse =
          emojiApplicationService.approve(EmojiApiConverter.toApproveRequest(emojiId, sub));

      // 6) Emoji 승인 결과를 표준 응답으로 감싸 반환한다.
      StandardResponse<ApproveEmojiPackResponse> payload = StandardResponse.ok(
          approveEmojiPackResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (Exception e) {
      // 7) Emoji 승인 처리 중 발생한 예외를 BadRequest 응답으로 변환한다.
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "Emoji 승인 처리 중 오류가 발생했습니다.", t0);
    }
  }
}
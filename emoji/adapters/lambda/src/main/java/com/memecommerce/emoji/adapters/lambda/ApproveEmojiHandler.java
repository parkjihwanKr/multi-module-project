package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.response.ApproveEmojiResponse;
import com.memecommerce.emotion.api.converter.EmojiApiConverter;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.request.GatewayRequestParams;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;

// Lambda Func name : "approve-emojis-adapters"
// Route Path : PATCH /v1/emojis/{id}/approve
public class ApproveEmojiHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final EmojiApplicationServiceV1 emojiApplicationService;
  public ApproveEmojiHandler() {
    this(PlatformWiring.emojiApplicationService());
  }

  public ApproveEmojiHandler(EmojiApplicationServiceV1 emojiApplicationService) {
    this.emojiApplicationService = Objects.requireNonNull(emojiApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) 시간 측정
    long t0 = System.nanoTime();

    // 2) sub 추출
    var httpRequest = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(httpRequest);
    try {
      // 3) PathParam 안의 id 추출
      String emojiId = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 4) Emoji 승인 요청
      ApproveEmojiResponse approveEmojiResponse
          = emojiApplicationService.approve(EmojiApiConverter.toApproveRequest(emojiId, sub));

      // 5) Emoji 최종 응답 반환
      StandardResponse<ApproveEmojiResponse> payload
          = StandardResponse.ok(approveEmojiResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    }catch (Exception e) {
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), "공통화 에러", t0);
    }
  }
}

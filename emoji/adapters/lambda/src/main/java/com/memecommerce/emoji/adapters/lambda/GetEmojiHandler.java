package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.response.GetEmojiResponse;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.request.GatewayRequestParams;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : "get-emojis-adapters"
// Route Path : GET /v1/emojis/{id}
@Slf4j
public class GetEmojiHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final EmojiApplicationServiceV1 emojiApplicationService;

  public GetEmojiHandler() {
    this(PlatformWiring.emojiApplicationService());
  }

  public GetEmojiHandler(EmojiApplicationServiceV1 emojiApplicationService) {
    this.emojiApplicationService = emojiApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    var httpRequest = new ApiGwV2RequestAdapter(event);
    long t0 = System.nanoTime();

    try {
      // 2) QueryStringParam 안의 id 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      GetEmojiResponse emojiResponse = emojiApplicationService.get(id);
      StandardResponse<GetEmojiResponse> payload = StandardResponse.ok(emojiResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    }catch (Exception e) {
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), "에러", t0);
    }
  }
}

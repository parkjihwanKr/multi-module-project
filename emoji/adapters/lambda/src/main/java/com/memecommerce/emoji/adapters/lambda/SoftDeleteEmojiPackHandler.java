package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emotion.api.converter.EmojiApiConverter;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;

// Lambda Func Name : "soft-delete-emojis-adapters"
// Route Path : PATCH /v1/emojis/{id}/soft-delete
public class SoftDeleteEmojiPackHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final EmojiApplicationServiceV1 emojiApplicationService;

  public SoftDeleteEmojiPackHandler() {
    this(PlatformWiring.emojiApplicationService());
  }

  public SoftDeleteEmojiPackHandler(EmojiApplicationServiceV1 emojiApplicationService) {
    this.emojiApplicationService = Objects.requireNonNull(emojiApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) ?‘ë‹µ ì²˜ë¦¬ ?œê°„??ì¸¡ì •?˜ê¸° ?„í•œ ?œì‘ ?œê°„??ê¸°ë¡?œë‹¤.
    long t0 = System.nanoTime();

    // 2) API Gateway ?”ì²­??ê³µí†µ ?”ì²­ ?´ëŒ‘?°ë¡œ ë³€?˜í•œ??
    var httpRequest = new ApiGwV2RequestAdapter(event);

    // 3) ?¸ì¦ ? í°?ì„œ ?¬ìš©???ë³„??subë¥?ì¶”ì¶œ?œë‹¤.
    String sub = AuthClaims.extractSub(httpRequest);

    try {
      // 4) ?”ì²­ ?Œë¼ë¯¸í„°?ì„œ SoftDelete ?€??Emoji IDë¥?ì¶”ì¶œ?œë‹¤.
      String emojiId = GatewayRequestParams.queryParamOrEmpty(httpRequest, "id");

      // 5) Emoji SoftDelete ?”ì²­ ê°ì²´ë¥??ì„±?˜ê³  ApplicationService??ì²˜ë¦¬ë¥??„ì„?œë‹¤.
      emojiApplicationService.softDelete(
          EmojiApiConverter.toSoftDeleteRequest(emojiId, sub, true));

      // 6) Emoji SoftDelete ?±ê³µ ?‘ë‹µ??ë°˜í™˜?œë‹¤.
      return ApiSuccessResponses.noContents(t0, context.getAwsRequestId());
    } catch (Exception e) {
      // 7) Emoji SoftDelete ì²˜ë¦¬ ì¤?ë°œìƒ???ˆì™¸ë¥?BadRequest ?‘ë‹µ?¼ë¡œ ë³€?˜í•œ??
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "Emoji SoftDelete ì²˜ë¦¬ ì¤??¤ë¥˜ê°€ ë°œìƒ?ˆìŠµ?ˆë‹¤.", t0);
    }
  }
}
package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.request.GetSummarizedEmojiPageRequest;
import com.memecommerce.emoji.port.usecase.response.GetSummarizedEmojiResponse;
import com.memecommerce.emoji.port.usecase.sort.EmojiSortType;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : "get-summarized-emojis-adapters"
// Route Path :
//   GET /v1/emojis/summarized?cursor=xxx&size=20&sort=LATEST&status=ACTIVE&mine=true
@Slf4j
public class GetSummarizedEmojiListHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final EmojiApplicationServiceV1 emojiApplicationService;

  public GetSummarizedEmojiListHandler() {
    this(PlatformWiring.emojiApplicationService());
  }

  public GetSummarizedEmojiListHandler(EmojiApplicationServiceV1 emojiApplicationService) {
    this.emojiApplicationService = Objects.requireNonNull(emojiApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    var httpRequest = new ApiGwV2RequestAdapter(event);
    long t0 = System.nanoTime();
    String sub = AuthClaims.extractSub(httpRequest);
    try {
      // 1) PageRequest, Emoji ?占쎌슜 QueryStringParam 異붿텧
      String cursor = httpRequest.queryParam(PageQueryParamNames.CURSOR);
      String sizeRaw = httpRequest.queryParam(PageQueryParamNames.SIZE);
      String sortRaw = httpRequest.queryParam(PageQueryParamNames.SORT);
      String statusRaw = httpRequest.queryParam(PageQueryParamNames.STATUS);
      String mineRaw = httpRequest.queryParam(PageQueryParamNames.MINE);

      // 2) 占??占쎌씠吏 ?占쎌슜 : size媛 ?占쎌쑝占?湲곕낯 ?占쎌씠吏 ?占쎄린 ?占쎌슜
      int size = PageRequestDefaults.DEFAULT_SIZE;
      if (sizeRaw != null && !sizeRaw.isBlank()) size = Integer.parseInt(sizeRaw.trim());

      // 3) DDB 泥섎━ 湲곕컲??而ㅼ꽌 湲곕컲 怨듯넻 ?占쎌씠吏 ?占쎌껌 泥섎━
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 4) GetSummarizedEmojiPageRequest 조립
      GetSummarizedEmojiPageRequest request = GetSummarizedEmojiPageRequest.of(
          pageRequest, EmojiSortType.from(sortRaw), sub,
          statusRaw,
          Boolean.parseBoolean(mineRaw)
      );

      // 5) ?占???占쏙옙?吏占?泥섎━???占쎈え?占쎌퐯 ?占쎌씠吏 泥섎━
      PageResult<GetSummarizedEmojiResponse> response = emojiApplicationService.summarized(request);

      // 6) 반환
      StandardResponse<PageResult<GetSummarizedEmojiResponse>> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (Exception e) {
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), "?占쎈윭", t0);
    }
  }
}


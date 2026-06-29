package com.memecommerce.memeemoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.memeemoji.contract.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.memeemoji.api.converter.MemeEmojiApiConverter;
import com.memecommerce.memeemoji.contract.usecase.response.GetMemeEmojiResponse;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : get-meme-emoji-adapters
 * Route Path : GET /v1/meme-emojis/{id}
 * */
@Slf4j
public class GetMemeEmojiHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final MemeEmojiApplicationServiceV1 memeEmojiApplicationService;

  public GetMemeEmojiHandler() {
    this(PlatformWiring.memeEmojiApplicationService());
  }

  public GetMemeEmojiHandler(MemeEmojiApplicationServiceV1 memeApplicationService){
    this.memeEmojiApplicationService = Objects.requireNonNull(memeApplicationService);
  }
  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 조회
    long t0 = System.nanoTime();

    var httpRequest = new ApiGwV2RequestAdapter(event);
    try {
      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      // 3) Route Path id 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 4) 밈모지 조회 요청
      GetMemeEmojiResponse response
          = memeEmojiApplicationService.get(
              MemeEmojiApiConverter.toGetRequest(sub, id));

      // 5) 밈모지 조회 최종 응답
      StandardResponse<GetMemeEmojiResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(), de.getMessage(), t0);
    }catch (Exception e) {
      return ApiErrorResponses.serverError(ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}


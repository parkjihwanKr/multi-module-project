package com.memecommerce.memeemoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.memeemoji.api.converter.MemeEmojiApiConverter;
import com.memecommerce.memeemoji.contract.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SoftDeleteMemeEmojiHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeEmojiApplicationServiceV1 memeEmojiApplicationService;

  public SoftDeleteMemeEmojiHandler() {
    this(PlatformWiring.memeEmojiApplicationService());
  }

  public SoftDeleteMemeEmojiHandler(MemeEmojiApplicationServiceV1 memeApplicationService){
    this.memeEmojiApplicationService = Objects.requireNonNull(memeApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 조회
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    // 2) sub 추출
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden(
          GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
          GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

    try {
      String id = GatewayRequestParams.requirePathParam(request, "id");
      memeEmojiApplicationService.softDeleteOrRestore(
          MemeEmojiApiConverter.toDeleteRequest(id, sub, true));

      return ApiSuccessResponses.noContents(t0, context.getAwsRequestId());
    } catch (IllegalStateException ise) {
      return ApiErrorResponses.serverError(
          ErrorCode.INVALID_JSON.getCode(), ise.getMessage(), t0);
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(), de.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}


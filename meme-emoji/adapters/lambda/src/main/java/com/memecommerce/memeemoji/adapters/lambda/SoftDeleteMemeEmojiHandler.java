package com.memecommerce.memeemoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.memeemoji.api.converter.MemeEmojiApiConverter;
import com.memecommerce.memeemoji.contract.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.wiring.MemeEmojiWiring;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

public class SoftDeleteMemeEmojiHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeEmojiApplicationServiceV1 applicationService;

  public SoftDeleteMemeEmojiHandler() {
    this(MemeEmojiWiring.applicationService());
  }

  public SoftDeleteMemeEmojiHandler(MemeEmojiApplicationServiceV1 memeApplicationService) {
    this.applicationService = Objects.requireNonNull(memeApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 조회
    long startedAtNanos = System.nanoTime();
    try {
      var request = new ApiGwV2RequestAdapter(event);

      // 2) sub 추출
      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      String id = GatewayRequestParams.requirePathParam(request, "id");
      applicationService.softDeleteOrRestore(MemeEmojiApiConverter.toDeleteRequest(id, sub, true));

      return ApiSuccessResponses.noContents(
          startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}

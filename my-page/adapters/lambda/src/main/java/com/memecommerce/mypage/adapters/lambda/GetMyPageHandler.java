package com.memecommerce.mypage.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.cart.wiring.CartWiring;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.emoji.wiring.EmojiWiring;
import com.memecommerce.memeemoji.wiring.MemeEmojiWiring;
import com.memecommerce.mypage.contract.app.MyPageApplicationServiceV1;
import com.memecommerce.mypage.contract.usecase.request.GetMyPageRequest;
import com.memecommerce.mypage.contract.usecase.response.GetMyPageResponse;
import com.memecommerce.mypage.wiring.MyPageWiring;
import com.memecommerce.order.wiring.OrderWiring;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.product.wiring.export.ProductExportWiring;
import com.memecommerce.promotion.wiring.PromotionWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;

public class GetMyPageHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MyPageApplicationServiceV1 applicationService;
  public GetMyPageHandler(MyPageApplicationServiceV1 applicationService){
    this.applicationService = applicationService;
  }

  public GetMyPageHandler(){
    this(MyPageWiring.applicationService(
        UserExportWiring.useOutboundPort(),
        ProductExportWiring.queryOutboundPort(),
        EmojiWiring.queryOutboundPort(),
        MemeEmojiWiring.queryOutboundPort(),
        CartWiring.queryOutboundPort(),
        PromotionWiring.queryOutboundPort(),
        OrderWiring.outboundPort()
    ));
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);
    try {
      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);


      // 7) 밈모지 요약 페이지 성공 응답 반환
      GetMyPageResponse response = applicationService.getMyPage(
          GetMyPageRequest.builder()
              .sub(sub)
              .build());
      StandardResponse<GetMyPageResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(),
          iae.getMessage(),
          t0
      );
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0
      );
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(),
          e.getMessage(),
          t0
      );
    }
  }
}

package com.memecommerce.meme.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.wiring.MemeWiring;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

// Lambda Func name : "check-meme-name-availability-adapters"
// Route Path : GET /v1/memes/duplicate?name="name"
public class CheckMemeNameAvailabilityHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final MemeApplicationServiceV1 applicationService;

  public CheckMemeNameAvailabilityHandler(){
    this(MemeWiring.applicationService());
  }

  public CheckMemeNameAvailabilityHandler(MemeApplicationServiceV1 applicationService){
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);

    try {
      // 1) jwt token 안에서 sub 추출
      String sub = AuthClaims.extractSub(req);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", t0);

      // 2) 밈 이름 조회 및 검증
      String name = GatewayRequestParams.requireQueryParam(req, "name");

      // 3) 중복 이름 검사
      applicationService.checkDuplicateName(name);
      return ApiSuccessResponses.ok(
          "해당 밈 이름을 사용할 수 있습니다.", t0, context.getAwsRequestId());
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), e.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(null, null, t0);
    }
  }
}


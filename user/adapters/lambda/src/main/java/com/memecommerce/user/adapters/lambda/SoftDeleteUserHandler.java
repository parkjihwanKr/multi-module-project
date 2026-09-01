package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.contract.app.UserApplicationServiceV1;
import com.memecommerce.user.wiring.UserWiring;

/*
 * Lambda name : soft-delete-user-adapters-${DeployEnv}
 * Route Path  : PATCH /v1/users/softDelete
 */
public class SoftDeleteUserHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final UserApplicationServiceV1 userApplicationService;

  public SoftDeleteUserHandler() {
    this(UserWiring.applicationService());
  }

  public SoftDeleteUserHandler(UserApplicationServiceV1 userApplicationService){
    this.userApplicationService = userApplicationService;
  }
  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    var httpRequest = new ApiGwV2RequestAdapter(event);
    long t0 = System.nanoTime();

    try {
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      userApplicationService.softDeleteOrRestore(
          UserApiConverter.toSoftDeleteOrRestoreRequest(sub, true));
      return ApiSuccessResponses.ok(null, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), t0);
    } catch (BusinessException be){
      return ApiErrorResponses.customError(
          be.getStatus(),
          be.getErrorCode(), be.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }
}

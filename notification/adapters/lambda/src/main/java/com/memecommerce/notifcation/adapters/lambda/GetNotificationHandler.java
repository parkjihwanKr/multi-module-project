package com.memecommerce.notifcation.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.notifcation.adapters.lambda.wiring.NotificationWiring;
import com.memecommerce.notifcation.port.app.NotificationApplicationServiceV1;
import com.memecommerce.notifcation.port.usecase.request.GetNotificationRequest;
import com.memecommerce.notifcation.port.usecase.response.GetNotificationResponse;
import com.memecommerce.notification.api.converter.NotificationApiConverter;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : "get-notifications-adapters"
// Route Path : GET /v1/notifications/{id}
@Slf4j
public class GetNotificationHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final NotificationApplicationServiceV1 notificationApplicationService;

  public GetNotificationHandler() {
    this(NotificationWiring.notificationApplicationService());
  }
  public GetNotificationHandler(NotificationApplicationServiceV1 notificationApplicationService){
    this.notificationApplicationService = notificationApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) ?占쎄컙 痢≪젙
    long t0 = System.nanoTime();

    // 2) Sub 추출
    var httpRequest = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(httpRequest);

    try {
      // 3) QueryStringParam ?占쎌쓽 id 異붿텧
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 4) Notification ?占쎄굔 議고쉶 ?占쎌껌
      GetNotificationRequest request = NotificationApiConverter.toGetRequest(sub, id);
      GetNotificationResponse response = notificationApplicationService.get(request);

      // 5) 理쒖쥌 ?占쎈떟
      StandardResponse<GetNotificationResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (BusinessException e) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(e.getErrorCode()),
          e.getErrorCode(), e.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}


package com.memecommerce.notifcation.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.notifcation.adapters.lambda.wiring.NotificationWiring;
import com.memecommerce.notifcation.port.app.NotificationApplicationServiceV1;
import com.memecommerce.notifcation.port.usecase.response.GetNotificationResponse;
import com.memecommerce.notification.api.converter.NotificationApiConverter;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : "get-summarized-notification-list-adapters"
// Route Path :
//   GET /v1/notifications/me?cursor=xxx&size=20
@Slf4j
public class GetSummarizedNotificationListHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final NotificationApplicationServiceV1 notificationApplicationService;

  public GetSummarizedNotificationListHandler() {
    this(NotificationWiring.notificationApplicationService());
  }

  public GetSummarizedNotificationListHandler(
      NotificationApplicationServiceV1 notificationApplicationService) {
    this.notificationApplicationService = Objects.requireNonNull(notificationApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) ?占쎄컙 痢≪젙
    long t0 = System.nanoTime();

    // 2) ?占쎌슜???占쎈퀎 占?異붿텧
    var httpRequest = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(httpRequest);

    try {
      // 3) query string 추출
      String cursor = httpRequest.queryParam(PageQueryParamNames.CURSOR);
      String sizeRaw = httpRequest.queryParam(PageQueryParamNames.SIZE);

      // 4) page request ?占쎌꽦
      int size = PageRequest.parseIntOrClamp(
          sizeRaw,
          PageRequestDefaults.DEFAULT_SIZE,
          PageRequestDefaults.MIN_SIZE,
          PageRequestDefaults.MAX_SIZE);
      PageRequest<G> pageRequest = PageRequest.of(size, cursor);

      // 5) app request ?占쎌꽦 占?議고쉶
      PageResult<GetNotificationResponse> response = notificationApplicationService.getMyPage(
          NotificationApiConverter.toGetMyPageRequest(sub, pageRequest));

      // 6) ?占쎈떟 諛섑솚
      StandardResponse<PageResult<GetNotificationResponse>> payload = StandardResponse.ok(response);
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


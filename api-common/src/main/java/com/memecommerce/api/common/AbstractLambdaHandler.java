package com.memecommerce.api.common;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;

public abstract class AbstractLambdaHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

  protected abstract Router routes();

  // 변화 감지 하는지 확인
  // #6 공통 API 응답 핸들러
  @Override
  public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent req, Context ctx) {
    try {
      return routes().dispatch(req);
    } catch (Exception e) {
      return Responses.error(500, "internal_error");
    }
  }
}

package com.memecommerce.api.common;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;

@FunctionalInterface
public interface Handler {
  APIGatewayProxyResponseEvent handle(ReqCtx ctx);
}
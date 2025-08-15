package com.memecommerce.lambdacore;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;

@FunctionalInterface
public interface Handler {
  APIGatewayProxyResponseEvent handle(ReqCtx ctx);
}
package com.memecommerce.lambdacore;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.regex.Matcher;

public class ReqCtx {
  private final APIGatewayProxyRequestEvent req;
  private final Matcher pathMatcher;
  private static final ObjectMapper om = new ObjectMapper();

  public ReqCtx(APIGatewayProxyRequestEvent req, Matcher pathMatcher) {
    this.req = req;
    this.pathMatcher = pathMatcher;
  }

  public String pathVar(String name) {
    try { return pathMatcher.group(name); }
    catch (IllegalArgumentException e) { return null; }
  }

  public String query(String key) {
    Map<String, String> q = req.getQueryStringParameters();
    return q != null ? q.get(key) : null;
  }

  public <T> T json(Class<T> clazz) {
    try {
      return om.readValue(req.getBody(), clazz);
    } catch (Exception e) {
      throw new RuntimeException("Invalid JSON body", e);
    }
  }

  public String header(String key) {
    Map<String, String> h = req.getHeaders();
    return h != null ? h.get(key) : null;
  }
}

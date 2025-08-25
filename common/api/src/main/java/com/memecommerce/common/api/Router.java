package com.memecommerce.common.api;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Router {
  private final List<Route> routes = new ArrayList<>();

  public Router GET(String regex, Handler h){
    routes.add(new Route("GET", Pattern.compile(regex), h));
    return this;
  }
  public Router POST(String regex, Handler h){
    routes.add(new Route("POST", Pattern.compile(regex), h));
    return this;
  }
  public Router PATCH(String regex, Handler h){
    routes.add(new Route("PATCH", Pattern.compile(regex), h));
    return this;
  }
  public Router DELETE(String regex, Handler h){
    routes.add(new Route("DELETE", Pattern.compile(regex), h));
    return this;
  }

  public APIGatewayProxyResponseEvent dispatch(APIGatewayProxyRequestEvent req) {
    String m = req.getHttpMethod();
    String p = req.getPath();
    for (Route r : routes) {
      if (!r.method().equalsIgnoreCase(m)){
        continue;
      }
      Matcher mat = r.pattern().matcher(p);
      if (mat.matches()) {
        return r.handler().handle(new ReqCtx(req, mat));
      }
    }
    return Responses.notFound();
  }
}

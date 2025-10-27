package com.memecommerce.product.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CreateProductHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    // 1. 상품을 만드는 주체가 Jwt토큰을 올바르게 가지고 있는지?
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);
    log.info("req : {}", GatewayHttpResponse.toJson(req));
    // 2. Jwt token claims안에 Role을 주입해서 처리할 수 있지만, 이는
    // 요금이 들기에 직접 Role : ROLE_ADMIN과 같은 문자열을 가지고 와서 처리

    // 3. 올바른 RequestDto 처리를 했는지?
    // 3-1. 파일 사이즈 규칙
    // 3-2. 비속어 있는지?
    // 3-3. 유저의 권한이 올바른지? (Seller, Admin 권한만 가능)

    // 4. User (FileId : your_profileImage_id)
    //    File (userSub : userSub, fileType : profileImage)
    //    File (userSub : userSub, fileType : role-doc)
    //    File (userSub : userSub, fileType : product)<-> Product
    return null;
  }
}

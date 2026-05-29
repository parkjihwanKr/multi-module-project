package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.product.port.app.ProductSearchApplicationServiceV1;
import java.util.Map;

/**
 * Route Path: GET /v1/products/search
 * Lambda Function Name: "search-products-adapters"
 */
public final class SearchProductsHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ProductSearchApplicationServiceV1 productSearchApplicationService;

  public SearchProductsHandler(ProductSearchApplicationServiceV1 productSearchApplicationService) {
    this.productSearchApplicationService = productSearchApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    try {
      // 1) QueryString 파라미터 추출
      Map<String, String> queryParams = event.getQueryStringParameters();

      // 2) Adapter 요청 DTO 생성 및 검증

      return null;

    } catch (IllegalArgumentException e) {
      // 6) 요청 검증 실패 응답 반환
      return jsonResponse(400, """
          {
            "success": false,
            "code": "PRODUCT_SEARCH-001",
            "message": "%s"
          }
          """.formatted(escapeJson(e.getMessage())));

    } catch (Exception e) {
      // 7) 서버 오류 응답 반환
      return jsonResponse(500, """
          {
            "success": false,
            "code": "PRODUCT_SEARCH-999",
            "message": "상품 검색 처리 중 서버 오류가 발생했습니다."
          }
          """);
    }
  }

  private APIGatewayV2HTTPResponse jsonResponse(int statusCode, String body) {
    return APIGatewayV2HTTPResponse.builder()
        .withStatusCode(statusCode)
        .withHeaders(Map.of(
            "Content-Type", "application/json; charset=utf-8"
        ))
        .withBody(body)
        .build();
  }

  private String escapeJson(String value) {
    if (value == null) {
      return "";
    }

    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"");
  }
}
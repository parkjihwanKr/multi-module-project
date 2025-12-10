package com.memecommerce.product.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.file.domain.service.FileServiceV1;
import com.memecommerce.file.infra.factory.FileServiceFactory;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.user.domain.exception.UserCustomException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DeleteProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ProductServiceV1 productService = ProductPorts.productService();
  private static final FileServiceV1 fileService
      = FileServiceFactory.fromEnv();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    var req = new ApiGwV2RequestAdapter(event);
    String userSub = extractSub(req);
    try {
      String productId = Optional.ofNullable(event.getPathParameters())
          .map(m -> m.get("id")).map(String::trim).orElse("");
      if (productId.isEmpty())
        throw new IllegalArgumentException("productId를 전달 받지 못했습니다.");
      // 1) 소유자 검증
      Product product = productService.findById(productId);
      if(!product.getUserSub().equals(userSub)){
        return ApiErrorResponses.forbidden("FORBIDDEN", "현재 사용자와 소유자가 일치하지 않습니다.", t0);
      }

      // 2) S3 오브젝트 삭제, File Entity 삭제
      List<FileRef> productImages = product.getImageList();
      List<FileRef> productCertificates = product.getCertificates();

      if(product.getImageKeyList().size() != productImages.size()){
        throw new NoSuchElementException(
            "현재 서버에 등록된 이미지 파일과 S3 Bucket에 등록된 오브젝트의 숫자가 다릅니다.");
      }
      if(product.getCertificateKeyList().size() != productCertificates.size()){
        throw new NoSuchElementException(
            "현재 서버에 등록된 증명서 파일과 S3 Bucket에 등록된 오브젝트의 숫자가 다릅니다.");
      }

      List<String> productImagePkList
          = productImages.stream().map(FileRef::getFilePk).toList();
      List<String> productImageSkList
          = productImages.stream().map(FileRef::getFileSk).toList();
      List<String> certDocPkList
          = productCertificates.stream().map(FileRef::getFilePk).toList();
      List<String> certDocSkList
          = productCertificates.stream().map(FileRef::getFileSk).toList();

      fileService.deleteProductFiles(userSub, productImagePkList, productImageSkList);
      fileService.deleteProductFiles(userSub, certDocPkList, certDocSkList);

      // 3) Product Entity 삭제
      productService.deleteById(productId);
      return ApiSuccessResponses.noContents(t0, event.getRequestContext().getRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0);
    } catch (ProductCustomException | UserCustomException ce) {
      String errorCode = ce.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode), errorCode, ce.getMessage(), t0);
    } catch (NoSuchElementException nee) {
      return ApiErrorResponses.notFound("NOT_FOUND", nee.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER_ERROR", e.getMessage(), t0);
    }
  }

  public static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null) return null;
    Object v = claims.get("sub");
    return v == null ? null : v.toString();
  }

}

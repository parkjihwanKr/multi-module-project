package com.memecommerce.product.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.types.FileMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.common.utils.FileExts;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.file.domain.service.FileServiceV1;
import com.memecommerce.file.infra.factory.FileServiceFactory;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.entity.ProductView;
import com.memecommerce.product.domain.service.ProductServiceV1;
import com.memecommerce.product.dto.ProductRequestDto;
import com.memecommerce.product.infra.converter.ProductConverter;
import com.memecommerce.product.infra.factory.ProductServiceFactory;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CreateProductHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final UserServiceV1 userService = UserServiceFactory.fromEnv();
  private final FileServiceV1 fileService = FileServiceFactory.fromEnv();
  private final ProductServiceV1 productService = ProductServiceFactory.fromEnv();
  private final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build().registerModule(new JavaTimeModule());

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    // 1. 상품을 만드는 주체가 Jwt토큰을 올바르게 가지고 있는지?
    long t0 = System.nanoTime();
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);
    log.info("req : {}", GatewayHttpResponse.toJson(req));

    try {
      // 2. Jwt token claims안에 Role을 주입해서 처리할 수 있지만, 이는
      // 요금이 들기에 직접 Role : ROLE_ADMIN, Role_SELLER와 같은 문자열을 가지고 와서 처리
      String userSub = extractSub(req);
      if(userSub == null)
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.jsonError(401, "UNAUTHORIZED", "no sub"));
      String allowedUserNickname = userService.isAllowedRoleAndGetNickname(userSub);

      // 3. 올바른 RequestDto 처리를 했는지?
      // 3-1. 파일 사이즈 규칙
      // 3-2. 비속어 있는지?
      // 3-3. 유저의 권한이 올바른지? (Seller, Admin 권한만 가능)
      ProductRequestDto.CreateDto requestProductDto = null;
      try {
        requestProductDto
            = OM.readValue(req.body(), ProductRequestDto.CreateDto.class);
      }catch (JsonProcessingException jpe) {
        throw new IllegalArgumentException("json parsing error");
      }

      for(FileMeta certificate :requestProductDto.getCertificates()){
        if (certificate.getSize() > 400)
          throw new IllegalStateException("파일 사이즈 규정에 맞지 않습니다.");
        if (!FileExts.isAllowedDocMime(certificate.getContentType()))
          throw new IllegalArgumentException("허용되지 않는 파일 확장자입니다.");
      }

      for(FileMeta image :requestProductDto.getImages()){
        if (image.getSize() > 400)
          throw new IllegalStateException("파일 사이즈 규정에 맞지 않습니다.");
        if (!FileExts.isAllowedImageMime(image.getContentType()))
          throw new IllegalArgumentException("허용되지 않는 이미지 확장자입니다.");
      }

      if(requestProductDto.getPrice() >= 0L
          && requestProductDto.getPrice() <= 99L){
        throw new IllegalArgumentException("상품 가격은 최소 100원부터 설정 가능합니다.");
      }else if(requestProductDto.getPrice() < 0L){
        throw new IllegalArgumentException("상품 가격은 음수로 설정이 불가능합니다.");
      }

      if(requestProductDto.getQuantity() >= 0L
          && requestProductDto.getQuantity() <10L){
        throw new IllegalArgumentException("상품 수량은 최소 10개부터 설정 가능합니다.");
      }else if (requestProductDto.getQuantity() < 0L ){
        throw new IllegalArgumentException("상품 수량은 음수로 설정 불가능합니다.");
      }

      if(ProfanityFilter.defaultFilter().contains(requestProductDto.getName()))
        throw new IllegalArgumentException("상품명에 비속어가 들어가있습니다.");
      if(ProfanityFilter.defaultFilter().contains(requestProductDto.getDescription()))
        throw new IllegalArgumentException("상품 설명에 비속어가 들어가있습니다.");

      // 4. 파일 추가
      List<FileRef> fileRefs = new ArrayList<>();
      String certificateType = "product-certificates";
      String imageType = "product-images";
      List<StoredFileRef> storedFileRefsByCert
          = fileService.createProductCert(
              requestProductDto.getCertificates(), userSub,
          certificateType, allowedUserNickname);
      fileRefs.addAll(
          ProductConverter.toFileRefList(
              storedFileRefsByCert, userSub, certificateType));
      List<StoredFileRef> storedFileRefsByImage
          = fileService.createProductImage(
          requestProductDto.getImages(), userSub,
          imageType, allowedUserNickname);
      fileRefs.addAll(
          ProductConverter.toFileRefList(
              storedFileRefsByImage, userSub, imageType));
      ProductView productView
          = ProductConverter.toProductView(
          requestProductDto.getName(), requestProductDto.getDescription(),
          requestProductDto.getQuantity(), requestProductDto.getPrice()
      );
      productService.create(productView, userSub);

      // 5. 응답 구성
      var resp = OM.createObjectNode();
      var respFileRefs = OM.createArrayNode();
      var respProduct = OM.createArrayNode();
      resp.set("respFileRefs", respFileRefs);
      resp.set("respProduct", respProduct);

      String json = OM.writeValueAsString(resp);
      GatewayHttpResponse ok = GatewayHttpResponse.jsonOk(json);

      long ms = (System.nanoTime() - t0) / 1_000_000;
      ok.headers().put("Server-Timing", "total;dur=" + ms);
      ok.headers().put("Timing-Allow-Origin", "*");

      return GatewayResponsesV2.toGateway(ok);
    }catch (IllegalStateException | IllegalArgumentException ie) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("iae : {}", ie.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
                  400, "BAD_REQUEST", ie.getMessage())
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    } catch (Exception e) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("iae : {}", e.toString());
      return GatewayResponsesV2.toGateway(
          GatewayHttpResponse.jsonError(
                  500, "BAD_REQUEST", e.getMessage())
              .withHeader("Server-Timing", "total;dur=" + ms)
              .withHeader("Timing-Allow-Origin", "*"));
    }
  }

  public static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null) return null;
    Object v = claims.get("sub");
    return v == null ? null : v.toString();
  }
}

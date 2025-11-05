package com.memecommerce.product.api.handler;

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
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.types.FileMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.common.utils.FileExts;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.common.warmup.gateway.GatewayHttpResponse;
import com.memecommerce.file.domain.service.FileServiceV1;
import com.memecommerce.file.infra.factory.FileServiceFactory;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductView;
import com.memecommerce.product.api.dto.ProductRequestDto;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.service.ProductServiceV1;
import com.memecommerce.product.infra.factory.ProductServiceFactory;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CreateProductHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final UserServiceV1 userService = UserServiceFactory.fromEnv();
  private final FileServiceV1 fileService = FileServiceFactory.fromEnv();
  private final ProductServiceV1 productService = ProductServiceFactory.fromEnv();
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build().registerModule(new JavaTimeModule());

  // 10MB
  private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;

  static {
    try {
      // 0) 공통 런타임 및 TLS, Class/JIT 기본 워밍
      WarmupCore.base();

      // 1) 환경변수에서 테이블명 읽고 DDB 커넥션/파티션키 워밍
      String usersTable   = System.getenv().getOrDefault("USERS_TABLE",    "memecommerce-users");
      String filesTable   = System.getenv().getOrDefault("FILES_TABLE",    "memecommerce-files");
      String productsTable= System.getenv().getOrDefault("PRODUCTS_TABLE", "memecommerce-products");

      if (usersTable != null && !usersTable.isBlank()) {
        // PK: sub
        WarmupDdb.warmup(AwsClients.DDB, usersTable, "sub");
      }
      if (filesTable != null && !filesTable.isBlank()) {
        // PK/SK: userSub, fileId
        WarmupDdb.warmup(AwsClients.DDB, filesTable, "userSub", "fileId");
      }
      if (productsTable != null && !productsTable.isBlank()) {
        // PK/SK: id, userSub
        WarmupDdb.warmup(AwsClients.DDB, productsTable, "id", "userSub");
      }

      // 2) Jackson 바인딩/직렬화 캐시 (상품 생성 DTO 기준)
      //   - 역직렬화 리더 준비
      OM.readerFor(ProductRequestDto.CreateDto.class);

      //   - 직렬화 라이터 준비 (응답/도메인에 자주 쓰는 타입들)
      OM.writerFor(ProductView.class);
      OM.writerFor(FileMeta.class);
      OM.writerFor(StoredFileRef.class);
      OM.writerFor(List.class); // list 직렬화 JIT

      // 3) 샘플 JSON으로 실제 역직렬화 경로 JIT (필드명 검증 + Deserializer 캐시 고정)
      final String _sampleCreateJson = """
      {
        "name": "샘플 상품",
        "description": "샘플 설명",
        "quantity": 10,
        "price": 1000,
        "images": [
          {"key":"img/a.png","contentType":"image/png","size":12345}
        ],
        "certificates": [
          {"key":"doc/a.pdf","contentType":"application/pdf","size":2222}
        ]
      }
      """;
      OM.readValue(_sampleCreateJson, ProductRequestDto.CreateDto.class);

      // 4) Converter/Service 경로의 초기 JIT
      //    - 정적 메서드/클래스 로딩 비용 선행
      ProductView.toView(
          UUID.randomUUID().toString(),"b","d",
          1L, 1L, "PENDING", "cover-image.png",
          List.of(), Instant.now(), List.of(), List.of());
      //    - 가벼운 JSON 직렬화 한 번 (ObjectWriter 경로 고정)
      OM.writeValueAsString(Map.of("ok", true));

      log.info("CreateProductHandler primed: usersTable={}, filesTable={}, productsTable={}",
          usersTable, filesTable, productsTable);
    } catch (Throwable t) {
      log.warn("CreateProductHandler priming failed: {}", t.toString());
    }
  }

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
        if (certificate.getSize() > MAX_FILE_SIZE_BYTES)
          throw new IllegalStateException("파일 사이즈 규정에 맞지 않습니다.");
        if (!FileExts.isAllowedDocMime(certificate.getContentType()))
          throw new IllegalArgumentException("허용되지 않는 파일 확장자입니다.");
      }

      for(FileMeta image :requestProductDto.getImages()){
        if (image.getSize() > MAX_FILE_SIZE_BYTES)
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
          ProductApiConverter.toFileRefList(
              storedFileRefsByCert, userSub, certificateType));
      List<StoredFileRef> storedFileRefsByImage
          = fileService.createProductImage(
          requestProductDto.getImages(), userSub, allowedUserNickname);
      fileRefs.addAll(
          ProductApiConverter.toFileRefList(
              storedFileRefsByImage, userSub, imageType));

      ProductCreateSpec productCreateSpec
          = ProductApiConverter.toCreateSpec(
              userSub, requestProductDto.getName(), requestProductDto.getDescription(),
          requestProductDto.getQuantity(), requestProductDto.getCoverImageKey(),
          requestProductDto.getImageKeyList(), requestProductDto.getCertificateKeyList(),
          requestProductDto.getPrice(), fileRefs);

      Product product
          = productService.create(productCreateSpec);

      ProductView productView = ProductView.toView(
          product.getId(), product.getName(), product.getDescription(),
          product.getQuantity() == null ? null : product.getQuantity().longValue(),
          product.getPrice()    == null ? null : product.getPrice().longValue(),
          product.getStatus(), product.getCoverImageKey(), product.getImageKeyList(),
          product.getCreatedAt(), product.getCertificates(), product.getImageList()
      );

      // 최종 응답: ok + product(ProductView)
      var resp = OM.createObjectNode();
      resp.put("ok", true);
      resp.put("message", getDefaultMessage());
      resp.set("product", OM.valueToTree(productView));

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
      log.warn("e : {}", e.toString());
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

  private static String getDefaultMessage(){
    return "차후 알림을 통해, 상품 등록 절차 및 상황을 알려드리겠습니다.";
  }
}

package com.memecommerce.product.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.domain.support.ProductAssert;
import com.memecommerce.product.infra.mapper.ProductSnapshotMapper;
import com.memecommerce.product.infra.mapper.ProductThumbnailSnapshotMapper;
import com.memecommerce.product.port.repository.ProductRepositoryV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.product.port.snapshot.ProductThumbnailSnapshot;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductServiceImplV1 implements ProductServiceV1 {
  private final ProductFactory productFactory;
  private final ProductRepositoryV1 productRepository;

  // 생성: 검증은 여기, 조립은 Factory.from()
  @Override
  public Product create(ProductCreateSpec spec) {
    // 필수값 검증 (필드명 기반 메시지)
    ProductAssert.requireNonNull("createSpec", spec);
    ProductAssert.requireNonBlank("userSub", spec.getUserSub());
    ProductAssert.requireNonBlank("name", spec.getName());

    ProductAssert.require(
        spec.getPrice() == null || spec.getPrice().longValue() >= 0L,
        "price는 양수여야합니다.");

    // (선택) 표지 규칙: cover -> images
    if (spec.getCoverImageKey() != null && spec.getImageKeyList() != null) {
      ProductAssert.require(
          spec.getImageKeyList().contains(spec.getCoverImageKey()),
          "coverImageKey는 imageList 안에 있어야합니다.");
    }

    Product product = productFactory.from(spec);
    productRepository.createOne(product);
    return product;
  }

  @Override
  public PageResult<Product> getProductsPage(ProductPageQuery query) {
    ProductAssert.requireNonNull("query", query);
    return productRepository.getProducts(query);
  }

  @Override
  public Product findById(String productId) {
    ProductAssert.requireNonBlank("productId", productId);
    return productRepository.getOne(productId)
        .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
  }

  @Override
  public ProductSnapshot findSnapshotById(String productId) {
    ProductAssert.requireNonBlank("productId", productId);
    Product product = productRepository.getOne(productId)
        .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
    return ProductSnapshotMapper.from(product);
  }

  @Override
  public ProductSnapshot findOnSaleSnapshotById(String productId) {
    ProductAssert.requireNonBlank("productId", productId);
    Product product = productRepository.getOne(productId)
        .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
    ProductStatus.isOnSale(product.getStatus());
    return ProductSnapshotMapper.from(product);
  }

  @Override
  public List<Product> findByIds(Set<String> ids){
    return productRepository.findByIds(ids);
  }

  @Override
  public ProductSnapshot findOnSaleById(String productId) {
    Product product = findById(productId);
    ProductStatus.isOnSale(product.getStatus());
    return ProductSnapshotMapper.from(product);
  }

  @Override
  public ProductThumbnailSnapshot findThumbnailById(String productId) {
    Product product = findById(productId);
    return ProductThumbnailSnapshotMapper.from(product);
  }

  @Override
  public List<ProductThumbnailSnapshot> batchFindThumbnailsByIds(Set<String> productIds) {
    List<Product> products = findByIds(productIds);
    // 굳이 ViewMapper로 이동시키지 않고 바로 빈 배열 반환
    if (products == null) return List.of();
    return ProductThumbnailSnapshotMapper.from(products);
  }

  @Override
  public Product update(ProductUpdateSpec spec) {
    // 0) 필수값 검증
    ProductAssert.requireNonNull("updateSpec", spec);
    ProductAssert.requireNonBlank("productId", spec.getId());
    ProductAssert.requireNonBlank("userSub", spec.getUserSub());

    // 1) 기존 로드 & 소유권 확인
    Product before = productRepository.getOne(spec.getId())
        .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
    ProductAssert.require(
        Objects.equals(before.getUserSub(), spec.getUserSub()),
        "상품의 주인이 아닙니다.");

    // 2) 스칼라 병합(null = 미변경) + 검증
    String name =
        ProductAssert.coalesce(spec.getName(), before.getName());
    String description =
        ProductAssert.coalesce(spec.getDescription(), before.getDescription());
    BigDecimal price = spec.getPrice();
    Boolean certVis =
        ProductAssert.coalesce(spec.getIsCertVisibility(), before.isCertVisibility());

    // 병합된 값 기준 필수/범위 검증
    ProductAssert.requireNonBlank("name", name);
    ProductAssert.require(
        price == null || price.longValue() >= 0,
        "price는 양수여야합니다.");

    // 3) 리스트 병합 정책
    //  - null이면 미변경, 값이 오면 "전체 교체"
    List<String> images = (spec.getImageKeyList() != null)
        ? dedupPreserveOrder(spec.getImageKeyList())
        : before.getImageKeyList();

    List<String> certs = (spec.getCertificateKeyList() != null)
        ? dedupPreserveOrder(spec.getCertificateKeyList())
        : before.getCertificateKeyList();

    // 4) cover 정책 (서비스에서 최종 결정)
    String cover = spec.getCoverImageKey();
    if (cover == null) {
      // 요청이 없으면 새 이미지 리스트 기준으로 자동 결정 (없으면 이전 값 유지)
      cover = (!ProductAssert.isEmpty(images))
          ? images.get(0)
          : before.getCoverImageKey();
    } else {
      // 요청이 있으면 포함성 확인
      ProductAssert.require(
          images != null && images.contains(cover),
          "coverImageKey는 imageKeyList안에 포함되어야합니다.");
    }

    // 5) (선택) 리스트 상한/키 패턴 검증 등 비즈니스 정책
    ProductAssert.require(
        images == null || images.size() <= 20,
        "imageKeyList의 사이즈는 20 이하여야합니다.");
    ProductAssert.require(
        certs == null || certs.size() <= 20,
        "certificateKeyList의 사이즈는 20 이하여야합니다.");
    // validateKeyPattern(images); validateKeyPattern(certs); // 필요 시

    // 6) 신규 파일 레퍼런스 정책(옵션)
    List<FileRef> fileRefs = (spec.getFileRefs() != null)
        ? dedupFileRefs(spec.getFileRefs())
        : null; // null은 "미변경", 빈 리스트는 "교체 후 없음"

    // 7) 여기서 “최종 결정된 값”으로 새로운 UpdateSpec을 빌드 → Factory에 조립만 위임
    ProductUpdateSpec resolved = ProductUpdateSpec.builder()
        .id(before.getId())
        .userSub(before.getUserSub())
        .name(name)
        .description(description)
        .price(price)
        .isCertVisibility(certVis)
        .coverImageKey(cover)
        .imageKeyList(images)
        .certificateKeyList(certs)
        .fileRefs(fileRefs)
        .build();

    // 8) 조립(도메인 파생 필드/시간 갱신 등은 Factory)
    Product after = productFactory.update(resolved, before);

    // 9) 저장
    return productRepository.updateOne(after);
  }

  @Override
  public void deleteById(String productId) {
    ProductAssert.requireNonBlank("productId", productId);
    findById(productId); // 존재 확인
    productRepository.deleteById(productId);
  }

  private static List<String> dedupPreserveOrder(List<String> in) {
    if (in == null) return null;
    LinkedHashSet<String> set = new LinkedHashSet<>();
    for (String k : in) {
      if (k == null) continue;
      String t = k.trim();
      if (!t.isEmpty()) set.add(t);
    }
    return new ArrayList<>(set);
  }

  private static List<FileRef> dedupFileRefs(List<FileRef> in) {
    if (in == null) return null;
    LinkedHashSet<FileRef> set = new LinkedHashSet<>();
    for (FileRef r : in) if (r != null) set.add(r);
    return new ArrayList<>(set);
  }
}

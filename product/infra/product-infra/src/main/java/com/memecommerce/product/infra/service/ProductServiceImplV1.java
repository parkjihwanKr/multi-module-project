package com.memecommerce.product.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import com.memecommerce.product.domain.service.ProductServiceV1;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductServiceImplV1 implements ProductServiceV1 {
  private final ProductFactory productFactory;
  private final ProductRepositoryV1 productRepository;

  // 생성: 검증은 여기, 조립은 Factory.from(...)
  @Override
  public Product create(ProductCreateSpec spec) {
    require(spec != null, "createSpec is required");

    require(nonBlank(spec.getUserSub()), "userSub is required");
    require(nonBlank(spec.getName()), "name is required");
    require(spec.getPrice() == null || spec.getPrice() >= 0L, "price must be >= 0");
    require(spec.getQuantity() == null || spec.getQuantity() >= 0L, "quantity must be >= 0");

    // (선택) 표지 규칙: cover ∈ images
    if (spec.getCoverImageKey() != null && spec.getImageKeyList() != null) {
      require(spec.getImageKeyList().contains(spec.getCoverImageKey()),
          "coverImageKey must be included in imageKeyList");
    }

    Product product = productFactory.from(spec);
    productRepository.createOne(product);
    return product;
  }

  @Override
  public PageResult<Product> getProductsPage(ProductPageQuery query) {
    require(query != null, "query is required");
    return productRepository.getProducts(query);
  }

  @Override
  public Product findById(String productId) {
    require(nonBlank(productId), "productId is required");
    return productRepository.getOne(productId)
        .orElseThrow(() -> new NoSuchElementException("해당 id에 맞는 Product가 없습니다."));
  }

  @Override
  public Product findOnSaleById(String productId) {
    Product product = findById(productId);
    ProductStatus.isOnSale(product.getStatus());
    return product;
  }

  // 업데이트: 모든 검증/정책 결정을 여기서 완료 → Factory는 조립만
  @Override
  public Product update(ProductUpdateSpec in) {
    require(in != null, "updateSpec is required");
    require(nonBlank(in.getId()), "productId is required");
    require(nonBlank(in.getUserSub()), "userSub is required");

    // 1) 기존 로드 & 소유권 확인
    Product before = productRepository.getOne(in.getId())
        .orElseThrow(() ->
            new NoSuchElementException("해당 id에 맞는 Product가 없습니다."));
    require(Objects.equals(
        before.getUserSub(), in.getUserSub()), "forbidden: not owner");

    // 2) 스칼라 병합(null = 미변경) + 검증
    String name = coalesce(in.getName(), before.getName());
    String description = coalesce(in.getDescription(), before.getDescription());
    Long price = coalesce(in.getPrice(), before.getPrice());
    Long quantity = coalesce(in.getQuantity(), before.getQuantity());
    Boolean certVis = coalesce(in.getIsCertVisibility(), before.isCertVisibility());

    require(nonBlank(name), "name is required");
    require(price == null || price >= 0, "price must be >= 0");
    require(quantity == null || quantity >= 0, "quantity must be >= 0");

    // 3) 리스트 병합 정책
    //  - null이면 미변경, 값이 오면 "전체 교체"
    List<String> images = (in.getImageKeyList() != null)
        ? dedupPreserveOrder(in.getImageKeyList())
        : before.getImageKeyList();

    List<String> certs  = (in.getCertificateKeyList() != null)
        ? dedupPreserveOrder(in.getCertificateKeyList())
        : before.getCertificateKeyList();

    // 4) cover 정책 (서비스에서 최종 결정)
    String cover = in.getCoverImageKey();
    if (cover == null) {
      // 요청이 없으면 새 이미지 리스트 기준으로 자동 결정 (없으면 이전 값 유지)
      cover = (!isEmpty(images)) ? images.get(0) : before.getCoverImageKey();
    } else {
      // 요청이 있으면 포함성 확인
      require(images != null && images.contains(cover),
          "coverImageKey must be included in imageKeyList");
    }

    // 5) (선택) 리스트 상한/키 패턴 검증 등 비즈니스 정책
    require(images == null || images.size() <= 20, "too many imageKeyList");
    require(certs  == null || certs.size()  <= 20, "too many certificateKeyList");
    // validateKeyPattern(images); validateKeyPattern(certs); // 필요 시

    // 6) 신규 파일 레퍼런스 정책(옵션)
    List<FileRef> fileRefs = (in.getFileRefs() != null)
        ? dedupFileRefs(in.getFileRefs())
        : null; // null은 "미변경", 빈 리스트는 "교체 후 없음"

    // 7) 여기서 “최종 결정된 값”으로 새로운 UpdateSpec을 빌드 → Factory에 조립만 위임
    ProductUpdateSpec resolved = ProductUpdateSpec.builder()
        .id(before.getId())
        .userSub(before.getUserSub())
        .name(name)
        .description(description)
        .price(price)
        .quantity(quantity)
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
    findById(productId); // 존재 확인
    productRepository.deleteById(productId);
  }

//  @Override
//  public List<FileRef> loadAllFileRefs(Product p) {
//    List<FileRef> out = new ArrayList<>();
//    if (p.getImageList() != null) out.addAll(p.getImageList());
//    if (p.getCertificates() != null) out.addAll(p.getCertificates());
//    return out;
//  }

  private static void require(boolean cond, String msg) {
    if (!cond) throw new IllegalArgumentException(msg);
  }

  private static boolean nonBlank(String s) {
    return s != null && !s.isBlank();
  }

  private static boolean isEmpty(List<?> xs) {
    return xs == null || xs.isEmpty();
  }

  private static <T> T coalesce(T a, T b) { return a != null ? a : b; }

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

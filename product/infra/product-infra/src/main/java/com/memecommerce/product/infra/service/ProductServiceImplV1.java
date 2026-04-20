package com.memecommerce.product.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.domain.support.ProductAssert;
import com.memecommerce.product.port.repository.ProductRepositoryV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductServiceImplV1 implements ProductServiceV1 {
  private final ProductFactory productFactory;
  private final ProductRepositoryV1 productRepository;

  @Deprecated
  @Override
  public Product create(ProductCreateSpec spec) {
    ProductAssert.requireNonNull("createSpec", spec);
    ProductAssert.requireNonBlank("userSub", spec.getUserSub());
    ProductAssert.requireNonBlank("name", spec.getName());

    ProductAssert.require(
        spec.getPrice() == null || spec.getPrice().longValue() >= 0L,
        "price는 양수여야합니다.");

    // cover -> images 포함성
    if (spec.getCoverImageKey() != null && spec.getImageKeyList() != null) {
      ProductAssert.require(
          spec.getImageKeyList().contains(spec.getCoverImageKey()),
          "coverImageKey는 imageList 안에 있어야합니다.");
    }

    // A안: Factory가 keyList만 조립
    Product product = productFactory.from(spec);
    productRepository.createOne(product);
    return product;
  }

  @Override
  public PageResult<Product> getSummarizedProductPage(GetSummarizedProductPageRequest request) {
    ProductPageQuery query = ProductPageQuery.from(toQueryMap(request), request.getOwnerSub());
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
    return ProductSnapshot.from(product);
  }

  @Override
  public ProductSnapshot findOnSaleSnapshotById(String productId) {
    ProductAssert.requireNonBlank("productId", productId);
    Product product = productRepository.getOne(productId)
        .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
    ProductStatus.isOnSale(product.getStatus());
    return ProductSnapshot.from(product);
  }

  @Override
  public List<Product> findByIds(Set<String> ids) {
    return productRepository.findByIds(ids);
  }

  @Override
  public ProductSnapshot findOnSaleById(String productId) {
    Product product = findById(productId);
    ProductStatus.isOnSale(product.getStatus());
    return ProductSnapshot.from(product);
  }

  @Override
  public Product update(ProductUpdateSpec spec) {
    ProductAssert.requireNonNull("updateSpec", spec);
    ProductAssert.requireNonBlank("productId", spec.getId());
    ProductAssert.requireNonBlank("userSub", spec.getUserSub());

    // 1) 기존 로드 & 소유권 확인
    Product before = productRepository.getOne(spec.getId())
        .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
    ProductAssert.require(
        Objects.equals(before.getUserSub(), spec.getUserSub()),
        "상품의 주인이 아닙니다.");

    // 2) 스칼라 병합
    String name = ProductAssert.coalesce(spec.getName(), before.getName());
    String description = ProductAssert.coalesce(spec.getDescription(), before.getDescription());
    BigDecimal price = spec.getPrice();
    Boolean certVis = ProductAssert.coalesce(spec.getIsCertVisibility(), before.isCertVisibility());

    ProductAssert.requireNonBlank("name", name);
    ProductAssert.require(price == null || price.longValue() >= 0, "price는 양수여야합니다.");

    // 3) 리스트 병합 정책: null=미변경, 값 오면 전체 교체
    List<String> images = (spec.getImageKeyList() != null)
        ? dedupPreserveOrder(spec.getImageKeyList())
        : before.getImageKeyList();

    List<String> certs = (spec.getCertificateKeyList() != null)
        ? dedupPreserveOrder(spec.getCertificateKeyList())
        : before.getCertificateKeyList();

    // 4) cover 정책
    String cover = spec.getCoverImageKey();
    if (cover == null) {
      cover = (!ProductAssert.isEmpty(images))
          ? images.get(0)
          : before.getCoverImageKey();
    } else {
      ProductAssert.require(
          images != null && images.contains(cover),
          "coverImageKey는 imageKeyList안에 포함되어야합니다.");
    }

    // 5) 상한 검증(선택)
    ProductAssert.require(images == null || images.size() <= 20, "imageKeyList의 사이즈는 20 이하여야합니다.");
    ProductAssert.require(certs == null || certs.size() <= 20, "certificateKeyList의 사이즈는 20 이하여야합니다.");

    // 6) resolved spec (A안: fileRefs 제거)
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
        .build();

    // 7) 조립(시간/파생필드 등)
    Product after = productFactory.update(resolved, before);

    // 8) 저장
    return productRepository.updateOne(after);
  }

  @Override
  public void deleteById(String productId) {
    ProductAssert.requireNonBlank("productId", productId);
    findById(productId);
    productRepository.deleteById(productId);
  }

  @Override
  public void checkDuplicateName(String name) {
    productRepository.assertNameNotDuplicated(name);
  }

  @Override
  public Product existAndValidById(String productId, String ownerSub) {
    Product product = findById(productId);
    if (product.getUserSub().equals(ownerSub))
      return product;
    throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
  }

  @Override
  public void deleteOwnedById(String productId, String ownerSub) {
    ProductAssert.requireNonBlank("productId", productId);
    ProductAssert.requireNonBlank("ownerSub", ownerSub);

    Product product = findById(productId);
    if (!product.getUserSub().equals(ownerSub))
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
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

  private static Map<String, String> toQueryMap(GetSummarizedProductPageRequest request) {
    Map<String, String> query = new HashMap<>();
    if (request == null) {
      return query;
    }

    put(query, "cursor", request.getPageRequest() == null ? null : request.getPageRequest().getCursor());
    if (request.getPageRequest() != null) {
      query.put("size", String.valueOf(request.getPageRequest().getSize()));
    }
    put(query, "mine", request.isMine() ? "true" : null);
    put(query, "index", request.getIndex());
    put(query, "asc", request.getAsc() == null ? null : String.valueOf(request.getAsc()));
    put(query, "status", request.getStatus());
    put(query, "statusPrefix", request.getStatusPrefix());
    put(query, "name", request.getName());
    put(query, "namePrefix", request.getNamePrefix());
    put(query, "priceFrom", request.getPriceFrom() == null ? null : String.valueOf(request.getPriceFrom()));
    put(query, "priceTo", request.getPriceTo() == null ? null : String.valueOf(request.getPriceTo()));
    put(query, "createdFrom", request.getCreatedFrom() == null ? null : String.valueOf(request.getCreatedFrom()));
    put(query, "createdTo", request.getCreatedTo() == null ? null : String.valueOf(request.getCreatedTo()));
    put(query, "updatedFrom", request.getUpdatedFrom() == null ? null : String.valueOf(request.getUpdatedFrom()));
    put(query, "updatedTo", request.getUpdatedTo() == null ? null : String.valueOf(request.getUpdatedTo()));
    return query;
  }

  private static void put(Map<String, String> query, String key, String value) {
    if (value != null && !value.isBlank()) {
      query.put(key, value);
    }
  }
}

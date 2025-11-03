package com.memecommerce.product.domain.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.domain.query.ProductIndexHint;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductServiceImplV1 implements ProductServiceV1 {
  private final ProductFactory productFactory;
  private final ProductRepositoryV1 productRepository;

  @Override
  public Product create(ProductCreateSpec createSpec) {
    Product product = productFactory.from(createSpec);
    productRepository.createOne(product);
    return product;
  }

  @Override
  public PageResult<Product> getProductsPage(ProductPageQuery query) {
    // 1) 유효성 (의도상 필수)
    if (query == null) throw new IllegalArgumentException("query is required");
    if (query.getUserSub() == null || query.getUserSub().isBlank()) {
      throw new IllegalArgumentException("userSub is required");
    }
    if (query.getStatus() == null || query.getStatus().isBlank()) {
      throw new IllegalArgumentException("status is required");
    }

    // 2) 페이지 사이즈 정규화 (기본 20, 허용 1~100)
    int clamped = (query.getPage() == null) ? 20 : query.getPage().clampSize(1, 100);
    PageRequest page = (query.getPage() == null)
        ? PageRequest.builder().size(clamped).build()
        : PageRequest.builder()
            .size(clamped)
            .cursor(query.getPage().getCursor())
            .build();

    // 3) 정렬 기본값: 최신순(내림차순=false)
    boolean asc = (query.getAsc() != null) ? query.getAsc() : false;

    // 4) 인덱스 전략 확정 + 필요한 필드만 담아 정규화
    ProductPageQuery normalized = ProductPageQuery.builder()
        .index(ProductIndexHint.STATUS_CREATED_AT) // 현재 정책 (확장 가능)
        .asc(asc)
        .page(page)
        .userSub(query.getUserSub())        // 후단 필터용
        .status(query.getStatus())          // PK
        .createdFrom(query.getCreatedFrom())// SK 범위(선택)
        .createdTo(query.getCreatedTo())    // SK 범위(선택)
        .build();

    // 5) 레포지토리 위임
    return productRepository.getMyProducts(normalized);
  }
}

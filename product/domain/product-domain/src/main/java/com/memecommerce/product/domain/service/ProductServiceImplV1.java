package com.memecommerce.product.domain.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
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
    if (query == null)
      throw new IllegalArgumentException("query is required");
    return productRepository.getProducts(query);
  }

  @Override
  public Product findById(String productId) {
    return productRepository.getOne(productId).orElseThrow(
        ()-> new NoSuchElementException("해당 id에 맞는 Product가 없습니다.")
    );
  }

  @Override
  public Product update(ProductUpdateSpec updateSpec) {
    Product beforeUpdateProduct
        = productRepository.getOne(updateSpec.getId()).orElseThrow(
        ()-> new NoSuchElementException("해당 id에 맞는 Product가 없습니다."));
    Product afterUpdateProduct
        = productFactory.update(updateSpec, beforeUpdateProduct);
    return productRepository.updateOne(afterUpdateProduct);
  }

  @Override
  public void deleteById(String productId) {
    findById(productId);
    productRepository.deleteById(productId);
  }

  @Override
  public List<FileRef> loadAllFileRefs(Product p) {
    List<FileRef> out = new ArrayList<>();

    if (p.getImageList() != null)
      out.addAll(p.getImageList());
    if (p.getCertificates() != null)
      out.addAll(p.getCertificates());

    return out;
  }
}

package com.memecommerce.product.port.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.port.usecase.command.CreateProductCommand;
import com.memecommerce.product.port.usecase.command.DeleteProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import com.memecommerce.product.port.usecase.result.CreateProductResult;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import com.memecommerce.product.port.usecase.result.GetSummarizedProductResult;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;
import java.util.Map;

public interface ProductApplicationServiceV1 {
  CreateProductResult create(CreateProductCommand command);
  UpdateProductResult update(UpdateProductCommand command);
  void delete(DeleteProductCommand command);
  GetProductResult getDetails(String productId, String sub);
  PageResult<GetSummarizedProductResult> getProductsPage(
      Map<String, String> query, String sub);
}

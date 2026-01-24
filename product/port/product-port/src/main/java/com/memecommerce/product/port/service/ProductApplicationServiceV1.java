package com.memecommerce.product.port.service;

import com.memecommerce.product.port.usecase.command.CreateProductCommand;
import com.memecommerce.product.port.usecase.command.DeleteProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import com.memecommerce.product.port.usecase.result.CreateProductResult;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;

public interface ProductApplicationServiceV1 {
  CreateProductResult create(CreateProductCommand command);
  UpdateProductResult update(UpdateProductCommand command);
  void delete(DeleteProductCommand command);
  GetProductResult getDetails(String productId, String sub);
}

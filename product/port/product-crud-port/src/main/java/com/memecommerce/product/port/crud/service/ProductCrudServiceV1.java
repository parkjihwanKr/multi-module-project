package com.memecommerce.product.port.crud.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.crud.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.crud.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.crud.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.crud.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.crud.usecase.result.PatchTagTxnResult;
import com.memecommerce.product.port.crud.usecase.result.PatchTxnResult;

public interface ProductCrudServiceV1 {
  Product existAndValidById(String productId, String ownerSub);

  CreateTxnResult create(CreateTxnCommand txnCommand);

  PatchTxnResult patch(PatchTxnCommand txnCommand);

  PatchTagTxnResult patchTag(PatchProductTagsTxnCommand command);
}

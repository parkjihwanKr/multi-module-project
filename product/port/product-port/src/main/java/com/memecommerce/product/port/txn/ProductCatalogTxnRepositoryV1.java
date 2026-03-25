package com.memecommerce.product.port.txn;

import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.UpdateTxnCommand;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.UpdateTxnResult;

public interface ProductCatalogTxnRepositoryV1{
  CreateTxnResult create(CreateTxnCommand command);
  UpdateTxnResult update(UpdateTxnCommand command);
}

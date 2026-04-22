package com.memecommerce.product.port.repository;

import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.UpdateTxnCommand;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.UpdateTxnResult;
import java.time.Instant;

public interface ProductTxnRepositoryV1 {
  CreateTxnResult create(CreateTxnCommand cmd, Instant now);
  UpdateTxnResult update(UpdateTxnCommand cmd, Instant now);
}

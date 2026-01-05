package com.memecommerce.order.port.repository;

import com.memecommerce.order.port.usecase.PrepareTxnCommand;
import com.memecommerce.order.port.usecase.PrepareTxnResult;

public interface OrderTxnRepositoryV1 {
   PrepareTxnResult prepare(PrepareTxnCommand command);
   // CreateTxnResult create(CreateTxnCommand cmd);
   // CancelTxnResult cancel(CancelTxnCommand cmd);
}


package com.memecommerce.order.port.repository;

import com.memecommerce.order.port.usecase.command.CancelPaidTxnCommand;
import com.memecommerce.order.port.usecase.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.command.CreateTxnCommand;
import com.memecommerce.order.port.usecase.command.PrepareTxnCommand;
import com.memecommerce.order.port.usecase.result.CancelTxnResult;
import com.memecommerce.order.port.usecase.result.CreateTxnResult;
import com.memecommerce.order.port.usecase.result.PrepareTxnResult;

public interface OrderTxnRepositoryV1 {
   PrepareTxnResult prepare(PrepareTxnCommand command);
   CreateTxnResult create(CreateTxnCommand command);
   CancelTxnResult cancel(CancelTxnCommand command);
   CancelTxnResult cancelPaidAsync(CancelPaidTxnCommand command);
}


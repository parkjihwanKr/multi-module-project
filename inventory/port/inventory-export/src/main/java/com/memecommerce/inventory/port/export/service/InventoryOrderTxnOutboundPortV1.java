package com.memecommerce.inventory.port.export.service;

import com.memecommerce.common.contract.transaction.AtomicWrite;
import com.memecommerce.inventory.port.export.usecase.command.InventoryOrderTxnCommand;
import java.util.List;

/** 계획 생성은 재고를 변경하지 않는다. 호출 app이 주문과 함께 원자적으로 커밋한다. */
public interface InventoryOrderTxnOutboundPortV1 {
  List<AtomicWrite> plan(InventoryOrderTxnCommand command);
}

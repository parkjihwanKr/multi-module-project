package com.memecommerce.order.port.burst.prepare.command;

import com.memecommerce.common.contract.transaction.AtomicWrite;
import com.memecommerce.order.port.usecase.command.PrepareOrderLinesCommand;
import java.util.List;

public record PrepareBurstProductOrderCommand(PrepareOrderLinesCommand order,
    int maxOrdersPerBuyer, String campaignId, List<AtomicWrite> writes) {
  public PrepareBurstProductOrderCommand { writes = List.copyOf(writes); }
}

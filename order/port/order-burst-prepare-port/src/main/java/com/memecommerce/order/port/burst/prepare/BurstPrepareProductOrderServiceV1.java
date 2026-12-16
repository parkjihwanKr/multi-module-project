package com.memecommerce.order.port.burst.prepare;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.burst.prepare.command.PrepareBurstProductOrderCommand;
import java.util.Optional;

public interface BurstPrepareProductOrderServiceV1 {
  void validateCampaign(String campaignId);
  Optional<Order> get(String id);
  Order prepare(PrepareBurstProductOrderCommand command);
}

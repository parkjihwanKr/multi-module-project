package com.memecommerce.order.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.port.usecase.general.command.CancelOrderCommand;
import com.memecommerce.order.port.usecase.general.command.CreateOrderCommand;
import com.memecommerce.order.port.usecase.general.command.GetMyProductOrderPageCommand;
import com.memecommerce.order.port.usecase.general.command.PrepareOrderCommand;
import com.memecommerce.order.port.usecase.general.command.UpdateOrderCommand;
import com.memecommerce.order.port.usecase.general.result.CancelOrderResult;
import com.memecommerce.order.port.usecase.general.result.CreateOrderResult;
import com.memecommerce.order.port.usecase.general.result.GetMyProductOrderResult;
import com.memecommerce.order.port.usecase.general.result.PrepareOrderResult;
import com.memecommerce.order.port.usecase.general.result.UpdateOrderResult;
import com.memecommerce.order.port.usecase.outbox.command.OutboxConsumeCommand;
import com.memecommerce.order.port.usecase.outbox.command.OutboxStreamCommand;

public interface OrderApplicationServiceV2 {
  PrepareOrderResult prepare(PrepareOrderCommand command);
  CreateOrderResult create(CreateOrderCommand command);
  CancelOrderResult cancel(CancelOrderCommand command);
  PageResult<GetMyProductOrderResult> getMyProductSummarizedPage(
      GetMyProductOrderPageCommand command);
  UpdateOrderResult update(UpdateOrderCommand command);
}

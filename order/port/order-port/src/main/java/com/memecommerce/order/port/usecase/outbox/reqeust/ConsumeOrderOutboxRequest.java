package com.memecommerce.order.port.usecase.outbox.reqeust;

import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxConsumeMessage;
import java.util.List;

public record ConsumeOrderOutboxRequest(List<OrderOutboxConsumeMessage> messages) {}
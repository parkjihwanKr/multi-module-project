package com.memecommerce.order.port.event.usecase.command;

import com.memecommerce.order.port.event.usecase.message.OrderOutboxConsumeMessage;
import java.util.List;

public record ConsumeOrderOutboxCommand(List<OrderOutboxConsumeMessage> messages) {}
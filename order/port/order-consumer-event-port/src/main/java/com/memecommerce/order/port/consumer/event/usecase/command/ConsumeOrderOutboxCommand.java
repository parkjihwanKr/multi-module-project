package com.memecommerce.order.port.consumer.event.usecase.command;

import com.memecommerce.order.port.consumer.event.usecase.message.OrderOutboxConsumeCommandMessage;
import java.util.List;

public record ConsumeOrderOutboxCommand(List<OrderOutboxConsumeCommandMessage> messages) {}
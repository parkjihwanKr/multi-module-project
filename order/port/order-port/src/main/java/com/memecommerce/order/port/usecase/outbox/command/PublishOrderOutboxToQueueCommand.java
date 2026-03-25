package com.memecommerce.order.port.usecase.outbox.command;

import java.util.List;

public record PublishOrderOutboxToQueueCommand(List<OrderOutboxStreamRecord> records) {}


package com.memecommerce.order.port.usecase.outbox.command;

import java.util.List;

public record PublishFileOutboxToQueueCommand(List<FileOutboxStreamRecord> list) {

}

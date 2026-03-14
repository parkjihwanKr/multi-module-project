package com.memecommerce.file.port.usecase.command;

import java.util.List;

public record PublishFileOutboxToQueueCommand(List<FileOutboxStreamRecord> records) {

}

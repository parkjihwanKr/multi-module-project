package com.memecommerce.file.contract.request;

import java.util.List;

public record PublishFileOutboxToQueueRequest(List<FileOutboxStreamRecord> records) {

}

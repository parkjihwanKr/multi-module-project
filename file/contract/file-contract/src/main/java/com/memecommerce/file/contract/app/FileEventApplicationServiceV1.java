package com.memecommerce.file.contract.app;

import com.memecommerce.file.contract.event.FileOutboxQueueMessage;
import com.memecommerce.file.contract.request.PublishFileOutboxToQueueRequest;

public interface FileEventApplicationServiceV1 {
  void publishFileOutbox(PublishFileOutboxToQueueRequest command);

  void consumeFileOutbox(FileOutboxQueueMessage message);
}

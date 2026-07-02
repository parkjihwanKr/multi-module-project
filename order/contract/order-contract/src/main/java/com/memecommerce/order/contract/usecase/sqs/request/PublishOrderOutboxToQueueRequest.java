package com.memecommerce.order.contract.usecase.sqs.request;

import com.memecommerce.order.contract.usecase.sqs.record.OrderOutboxStreamRequestRecord;
import java.util.List;

public record PublishOrderOutboxToQueueRequest(List<OrderOutboxStreamRequestRecord> records) {}


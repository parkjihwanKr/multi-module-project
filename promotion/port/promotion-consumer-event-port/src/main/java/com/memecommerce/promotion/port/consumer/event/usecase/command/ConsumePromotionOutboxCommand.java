package com.memecommerce.promotion.port.consumer.event.usecase.command;

import com.memecommerce.promotion.port.consumer.event.usecase.message.PromotionOutboxConsumeCommandMessage;
import java.util.List;

public record ConsumePromotionOutboxCommand(List<PromotionOutboxConsumeCommandMessage> messages) {

}

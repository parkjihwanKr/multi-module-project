package com.memecommerce.order.port.dto;

import com.memecommerce.order.domain.entity.Order;

public record PrepareOrderResult(Order order, boolean hasExisting) {}


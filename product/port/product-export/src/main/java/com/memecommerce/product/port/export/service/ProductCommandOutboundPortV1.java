package com.memecommerce.product.port.export.service;


import com.memecommerce.product.port.export.snapshot.ProductSnapshot;

public interface ProductCommandOutboundPortV1 {
  ProductSnapshot updateSoldOut(String productId);
}

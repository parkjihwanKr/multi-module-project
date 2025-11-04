package com.memecommerce.product.domain.query;

public enum ProductIndexHint {
  USER_SUB,                         // UserSubIndex (PK=userSub, SK=statusCreatedAt)
  USER_SUB_CREATED_AT,              // UserSubCreatedAtIndex (PK=name, SK=createdAt)
  STATUS_CREATED_AT,                // StatusCreatedAtIndex (PK=status, SK=createdAt)
  STATUS_PRICE,                     // StatusPriceIndex (PK=status, SK=price)
  STATUS_UPDATED_AT,                // UpdatedAtIndex (PK=status, SK=updatedAt)
  SCAN                              // 테이블 스캔 + 필터
}

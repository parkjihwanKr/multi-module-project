package com.memecommerce.promotion.port.usecase.query;

import com.memecommerce.promotion.port.usecase.request.GetPromotionListRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPromotionListQuery {

  @Builder
  private GetPromotionListQuery(){

  }

  public static GetPromotionListQuery from(GetPromotionListRequest request){
    return GetPromotionListQuery.builder().build();
  }
}

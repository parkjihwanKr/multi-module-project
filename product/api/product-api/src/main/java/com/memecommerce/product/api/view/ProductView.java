package com.memecommerce.product.api.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProductView {
  private String id;
  private String name;
  private String description;
  private BigDecimal price;
  private String status;
  private String categories;
  private String ownerNickname;
  private Long createdAt;
  private String coverImageKey;
  private List<String> imageKeyList;
  private boolean certVisibility;
  private boolean isAvailName;
}

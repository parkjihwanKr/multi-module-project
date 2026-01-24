package com.memecommerce.product.api.converter;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.api.dto.ProductRequestDto.CreateDto;
import com.memecommerce.product.api.dto.ProductRequestDto.UpdateOneDto;
import com.memecommerce.product.api.view.ProductPageView;
import com.memecommerce.product.api.view.ProductPageView.ItemView;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.command.CreateProductCommand;
import com.memecommerce.product.port.usecase.command.DeleteProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import com.memecommerce.product.port.usecase.result.CreateProductResult;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class ProductApiConverter {
  private ProductApiConverter(){}

  public static CreateProductCommand toCreateCommand(CreateDto dto, String userSub) {
    return CreateProductCommand.builder()
        .name(dto.getName())
        .description(dto.getDescription())
        .quantity(dto.getQuantity())
        .imageKeyList(dto.getImageKeyList())
        .coverImageKey(dto.getCoverImageKey())
        //.certificates(dto.getCertificates())
        //.images(dto.getCertificates())
        .userSub(userSub)
        .build();
  }

  public static DeleteProductCommand toDeleteCommand(String userSub, String productId) {
    return DeleteProductCommand.builder()
        .id(productId)
        .userSub(userSub)
        .build();
  }

  public static UpdateProductCommand toUpdateCommand(UpdateOneDto dto) {
    return UpdateProductCommand.builder().name(dto.getName()).build();
  }

  private static final Method GET_COVER_IMAGE_KEY = resolveCoverGetter();

  private static Method resolveCoverGetter() {
    try {
      return Product.class.getMethod("getCoverImageKey");
    } catch (Exception ignore) {
      return null;
    }
  }

  public static ProductPageView.PageView toPageView(PageResult<Product> page) {
    List<ItemView> items = new ArrayList<>();
    List<Product> list = page.getItems();

    if (list != null) {
      for (Product p : list) {
        items.add(toItemView(p));
      }
    }

    return ProductPageView.PageView.from(
        page.isHasMore(),
        page.getNextCursor(),
        items
    );
  }

  public static ItemView toItemView(Product p) {
    String createdAt = p.getCreatedAt() == null
        ? null
        : p.getCreatedAt().toString();

    String coverImageKey = null;
    try {
      Object v = (GET_COVER_IMAGE_KEY == null) ? null : GET_COVER_IMAGE_KEY.invoke(p);
      if (v != null) {
        coverImageKey = v.toString();
      }
    } catch (Exception ignore) {
      // log.debug("coverImageKey invoke ignored: {}", ignore.toString());
    }

    return ItemView.builder()
        .id(safeStr(p.getId()))
        .name(safeStr(p.getName()))
        .price(p.getPrice())
        .status(safeStr(p.getStatus()))
        .description(safeStr(p.getDescription()))
        .createdAt(createdAt)
        .userSub(safeStr(p.getUserSub()))
        .coverImageKey(coverImageKey)
        .build();
  }

  public static ProductView toAvailNameView(String name, boolean isAvail) {
    return ProductView.builder()
        .name(name)
        .isAvailName(isAvail)
        .build();
  }

  public static ProductView toView(CreateProductResult productResult) {
    return ProductView.builder()
        .id(productResult.getId())
        .name(productResult.getName())
        .description(productResult.getDescription())
        .ownerNickname(productResult.getOwnerNickname())
        .price(productResult.getPrice())
        // .status(productResult.getStatus())
        .coverImageKey(productResult.getCoverImageKey())
        .imageKeyList(productResult.getImageKeyList())
        // .createdAt(productResult.getCreatedAt())
        //.certificates(productResult.getCertificatesToString())
        //.imageList(productResult.getImageList())
        .certVisibility(productResult.isCertVisibility())
        .build();
  }

  public static ProductView toView(GetProductResult productResult) {
    return ProductView.builder()
        .id(productResult.getId())
        .name(productResult.getName())
        .description(productResult.getDescription())
        .ownerNickname(productResult.getOwnerNickname())
        .price(productResult.getPrice())
        // .status(productResult.getStatus())
        .coverImageKey(productResult.getCoverImageKey())
        .imageKeyList(productResult.getImageKeyList())
        // .createdAt(productResult.getCreatedAt())
        //.certificates(productResult.getCertificatesToString())
        //.imageList(productResult.getImageList())
        .certVisibility(productResult.isCertVisibility())
        .build();
  }

  public static ProductView toView(UpdateProductResult productResult){
    return ProductView.builder().build();
  }

  private static String safeStr(Object v) {
    return v == null ? null : v.toString();
  }
}

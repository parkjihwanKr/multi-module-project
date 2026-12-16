package com.memecommerce.promotion.app.schedule;

import static org.junit.jupiter.api.Assertions.*;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.query.usecase.GetPromotionListQuery;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class PromotionBannerTypesTest {
  @Test
  void publishesMainBannersAndTimeSalesTogether() {
    var types = new ArrayList<String>();
    var query = (PromotionQueryServiceV1) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[] {PromotionQueryServiceV1.class}, (proxy, method, args) -> {
          if (!method.getName().equals("getList")) return List.of();
          var request = (GetPromotionListQuery) args[0];
          types.add(request.getType());
          return List.of(Promotion.builder().id(request.getType()).type(PromotionType.from(request.getType())).build());
        });
    AtomicReference<List<Promotion>> published = new AtomicReference<>();
    new ProcessDuePromotionScheduleApplicationServiceImplV1(Clock.systemUTC(), query, null,
        (items, now) -> published.set(items)).processDue();
    assertEquals(List.of(PromotionType.MAIN_BANNER.getCode(), PromotionType.TIME_SALE.getCode()), types);
    assertEquals(2, published.get().size());
  }
}

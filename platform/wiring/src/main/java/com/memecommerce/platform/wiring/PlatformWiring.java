package com.memecommerce.platform.wiring;

import com.memecommerce.cart.port.app.CartApplicationServiceV1;
import com.memecommerce.cart.port.export.CartQueryOutboundPortV1;
import com.memecommerce.cart.wiring.CartWiring;
import com.memecommerce.comment.port.app.CommentApplicationServiceV1;
import com.memecommerce.comment.port.app.ReplyApplicationServiceV1;
import com.memecommerce.comment.port.export.CommentQueryOutboundPortV1;
import com.memecommerce.comment.wiring.CommentWiring;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.wiring.CommerceCatalogOutboxWiring;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.wiring.CatalogWiring;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.wiring.EmojiWiring;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.wiring.InventoryWiring;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.wiring.MemeWiring;
import com.memecommerce.memeemoji.port.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.wiring.MemeEmojiWiring;
import com.memecommerce.mypage.contract.app.MyPageApplicationServiceV1;
import com.memecommerce.mypage.wiring.MyPageWiring;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.wiring.NotificationWiring;
import com.memecommerce.order.port.app.CheckoutOrderApplicationServiceV1;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.wiring.OrderWiring;
import com.memecommerce.payment.port.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentRefundOutboundPortV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.wiring.PaymentWiring;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.export.PostQueryOutboundPortV1;
import com.memecommerce.post.wiring.PostWiring;
import com.memecommerce.product.contract.app.ProductApplicationServiceV1;
import com.memecommerce.product.contract.app.ProductEventApplicationServiceV1;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.product.wiring.ProductWiring;
import com.memecommerce.product.wiring.event.ProductEventWiring;
import com.memecommerce.product.wiring.export.ProductExportWiring;
import com.memecommerce.promotion.port.app.ProcessDailyPromotionPerformanceApplicationServiceV1;
import com.memecommerce.promotion.port.app.ProcessPromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.app.PromotionRetentionApplicationServiceV1;
import com.memecommerce.promotion.port.export.PromotionQueryOutboundPortV1;
import com.memecommerce.promotion.wiring.PromotionWiring;
import com.memecommerce.reaction.port.app.ReactionApplicationServiceV1;
import com.memecommerce.reaction.port.app.ReactionCleanupApplicationServiceV1;
import com.memecommerce.reaction.port.service.ReactionQueryServiceV1;
import com.memecommerce.reaction.wiring.ReactionWiring;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.wiring.InventoryReservationWiring;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.wiring.export.UserExportWiring;

public final class PlatformWiring {
  private PlatformWiring() {}
  private static volatile UserQueryOutboundPortV1 cachedUserQueryOutboundPort;
  private static volatile FileOutboundPortV1 cachedFileOutboundPort;
  private static volatile ProductQueryOutboundPortV1 cachedProductQueryOutboundPort;
  private static volatile ProductCommandOutboundPortV1 cachedProductCommandOutboundPort;
  private static volatile OrderQueryOutboundPortV1 cachedOrderQueryOutboundPort;
  private static volatile InventoryQueryOutboundPortV1 cachedInventoryQueryOutboundPort;
  private static volatile InventoryCommandOutboundPortV1 cachedInventoryCommandOutboundPort;
  private static volatile InventoryReservationCommandOutboundPortV1 cachedInventoryReservationOutboundPort;
  private static volatile InventoryReservationQueryOutboundPortV1
      cachedInventoryReservationQueryOutboundPort;
  private static volatile InventoryReservationCommandOutboundPortV1
      cachedInventoryReservationCommandOutboundPort;

  public static UserQueryOutboundPortV1 userQueryOutboundPort() {
    if (cachedUserQueryOutboundPort != null) return cachedUserQueryOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedUserQueryOutboundPort == null)
        cachedUserQueryOutboundPort = UserExportWiring.useOutboundPort();
      return cachedUserQueryOutboundPort;
    }
  }

  public static FileOutboundPortV1 fileOutboundPort() {
    if (cachedFileOutboundPort != null) return cachedFileOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedFileOutboundPort == null)
        cachedFileOutboundPort = FileExportWiring.outboundPort();
      return cachedFileOutboundPort;
    }
  }

  public static ProductQueryOutboundPortV1 productQueryOutboundPort() {
    if (cachedProductQueryOutboundPort != null) return cachedProductQueryOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedProductQueryOutboundPort == null)
        cachedProductQueryOutboundPort = ProductExportWiring.queryOutboundPort();
      return cachedProductQueryOutboundPort;
    }
  }

  public static ProductCommandOutboundPortV1 productCommandOutboundPort() {
    if (cachedProductCommandOutboundPort != null) return cachedProductCommandOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedProductCommandOutboundPort == null)
        cachedProductCommandOutboundPort = ProductExportWiring.commandOutboundPort();
      return cachedProductCommandOutboundPort;
    }
  }

  public static OrderQueryOutboundPortV1 orderQueryOutboundPort() {
    if (cachedOrderQueryOutboundPort != null) return cachedOrderQueryOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedOrderQueryOutboundPort == null)
        cachedOrderQueryOutboundPort = OrderWiring.outboundPort();
      return cachedOrderQueryOutboundPort;
    }
  }

  public static InventoryCommandOutboundPortV1 inventoryCommandOutboundPort() {
    if (cachedInventoryCommandOutboundPort != null) return cachedInventoryCommandOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedInventoryCommandOutboundPort == null)
        cachedInventoryCommandOutboundPort = InventoryWiring.inventoryCommandOutboundPort();
      return cachedInventoryCommandOutboundPort;
    }
  }

  public static InventoryQueryOutboundPortV1 inventoryQueryOutboundPort() {
    if (cachedInventoryQueryOutboundPort != null) return cachedInventoryQueryOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedInventoryQueryOutboundPort == null)
        cachedInventoryQueryOutboundPort = InventoryWiring.inventoryQueryOutboundPort();
      return cachedInventoryQueryOutboundPort;
    }
  }

  public static InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort() {
    if (cachedInventoryReservationOutboundPort != null)
      return cachedInventoryReservationOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedInventoryReservationOutboundPort == null)
        cachedInventoryReservationOutboundPort
            = InventoryReservationWiring.commandOutboundPort();
      return cachedInventoryReservationOutboundPort;
    }
  }

  public static InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort(){
    if (cachedInventoryReservationQueryOutboundPort != null)
      return cachedInventoryReservationQueryOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedInventoryReservationQueryOutboundPort == null)
        cachedInventoryReservationQueryOutboundPort
            = InventoryReservationWiring.queryOutboundPort();
      return cachedInventoryReservationQueryOutboundPort;
    }
  }

  public static InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort() {
    if (cachedInventoryReservationCommandOutboundPort != null)
      return cachedInventoryReservationCommandOutboundPort;
    synchronized (PlatformWiring.class) {
      if (cachedInventoryReservationCommandOutboundPort == null)
        cachedInventoryReservationCommandOutboundPort
            = InventoryReservationWiring.commandOutboundPort();
      return cachedInventoryReservationCommandOutboundPort;
    }
  }

  // Product BC
  private static volatile ProductApplicationServiceV1 cachedProductApp;
  private static volatile ProductEventApplicationServiceV1 cachedProductEventApp;

  // Order BC
  private static volatile OrderApplicationServiceV2 cachedOrderApp;
  private static volatile OrderEventApplicationServiceV1 cachedOrderEventApp;
  private static volatile CheckoutOrderApplicationServiceV1 cachedOrderCheckoutApp;

  // Payment BC
  private static volatile PaymentApplicationServiceV1 cachedPaymentApp;
  private static volatile PaymentEventApplicationServiceV1 cachedPaymentEventApp;
  private static volatile PaymentQueryOutboundPortV1 cachedPaymentQueryOutboundPort;
  private static volatile PaymentCommandOutboundPortV1 cachedPaymentCommandOutboundPort;
  private static volatile PaymentRefundOutboundPortV1 cachedPaymentRefundOutboundPort;
  private static volatile PaymentProviderGatewayServiceV1 cachedPaymentProviderGatewayService;

  // Meme BC
  private static volatile MemeApplicationServiceV1 cachedMemeApplicationService;
  private static volatile MemeEmojiApplicationServiceV1 cachedMemeEmojiApplicationService;
  private static volatile MemeEmojiQueryOutboundPortV1 cachedMemeEmojiQueryOutboundPort;

  // Emoji BC
  private static volatile EmojiApplicationServiceV1 cachedEmojiApplicationService;
  private static volatile EmojiQueryOutboundPortV1 cachedEmojiQueryOutboundPort;

  // Notification BC
  private static volatile NotificationCommandOutboundPortV1 cachedNotificationCommandOutboundPort;

  // Promotion BC
  private static volatile PromotionApplicationServiceV1 cachedPromotionApplicationService;
  private static volatile PromotionRetentionApplicationServiceV1 cachedPromotionRetentionApplicationService;
  private static volatile ProcessPromotionScheduleApplicationServiceV1
      cachedProcessPromotionScheduleApplicationService;
  private static volatile ProcessDailyPromotionPerformanceApplicationServiceV1
      cachedProcessDailyPromotionPerformanceApplicationService;
  private static volatile PromotionQueryOutboundPortV1 cachedPromotionQueryOutboundPort;

  // Post BC
  private static volatile PostApplicationServiceV1 cachedPostApplicationService;
  private static volatile PostQueryOutboundPortV1 cachedPostQueryOutboundPort;

  // Comment BC
  private static volatile CommentApplicationServiceV1 cachedCommentApplicationService;
  private static volatile ReplyApplicationServiceV1 cachedReplyApplicationService;
  private static volatile CommentQueryOutboundPortV1 cachedCommentQueryOutboundPort;

  // Reaction BC
  private static volatile ReactionApplicationServiceV1 cachedReactionApplicationService;
  private static volatile ReactionCleanupApplicationServiceV1 cachedReactionCleanupApplicationService;
  private static volatile ReactionQueryServiceV1 cachedReactionQueryService;

  // Cart BC
  private static volatile CartApplicationServiceV1 cachedCartApplicationService;
  private static volatile CartQueryOutboundPortV1 cachedCartQueryOutboundPort;

  // Commerce-Catalog
  private static volatile CommerceCatalogApplicationServiceV1 cachedCatalogApplicationService;
  private static volatile CommerceCatalogOutboxOutboundPortV1 cachedCatalogOutboxOutboundPort;

  // my-page
  private static volatile MyPageApplicationServiceV1 cachedMyPageApplicationService ;

  public static ProductApplicationServiceV1 productApplicationService() {
    if (cachedProductApp != null) return cachedProductApp;

    synchronized (PlatformWiring.class) {
      if (cachedProductApp == null) {
        cachedProductApp =
            ProductWiring.productApplicationService(
                userQueryOutboundPort(),
                fileOutboundPort(),
                notificationCommandOutboundPort(),
                inventoryQueryOutboundPort(),
                catalogOutboxOutboundPort()
            );
      }
      return cachedProductApp;
    }
  }

  public static ProductEventApplicationServiceV1 productEventApplicationService() {
    if (cachedProductEventApp != null) return cachedProductEventApp;

    synchronized (PlatformWiring.class) {
      if (cachedProductEventApp == null) {
        cachedProductEventApp =
            ProductEventWiring.productEventApplicationService(notificationCommandOutboundPort());
      }
      return cachedProductEventApp;
    }
  }

  public static OrderApplicationServiceV2 orderApplicationService() {
    if (cachedOrderApp != null) return cachedOrderApp;

    synchronized (PlatformWiring.class) {
      if (cachedOrderApp == null) {
        cachedOrderApp =
            OrderWiring.applicationService(
                userQueryOutboundPort(),
                productQueryOutboundPort(),
                productCommandOutboundPort(),
                inventoryReservationOutboundPort(),
                inventoryReservationQueryOutboundPort(),
                inventoryCommandOutboundPort(),
                inventoryQueryOutboundPort(),
                paymentQueryOutboundPort(),
                paymentProviderGatewayService(),
                paymentCommandOutboundPort(),
                notificationCommandOutboundPort(),
                emojiQueryOutboundPort(),
                memeEmojiQueryOutboundPort());
      }
      return cachedOrderApp;
    }
  }

  public static OrderEventApplicationServiceV1 orderEventApplicationService() {
    if (cachedOrderEventApp != null) return cachedOrderEventApp;

    synchronized (PlatformWiring.class) {
      if (cachedOrderEventApp == null) {
        cachedOrderEventApp =
            OrderWiring.orderEventApplicationService(
                userQueryOutboundPort(), productQueryOutboundPort(),
                productCommandOutboundPort(),
                inventoryReservationQueryOutboundPort(),
                inventoryReservationOutboundPort(),
                inventoryQueryOutboundPort(),
                inventoryCommandOutboundPort(),
                paymentQueryOutboundPort(),
                paymentCommandOutboundPort(),
                paymentRefundOutboundPort());
      }
      return cachedOrderEventApp;
    }
  }

  public static CheckoutOrderApplicationServiceV1 orderCheckoutApplicationService() {
    if (cachedOrderCheckoutApp != null) return cachedOrderCheckoutApp;

    synchronized (PlatformWiring.class) {
      if (cachedOrderCheckoutApp == null) {
        cachedOrderCheckoutApp =
            OrderWiring.checkoutApplicationService(
                cartQueryOutboundPort(),
                userQueryOutboundPort(),
                productQueryOutboundPort(),
                inventoryReservationCommandOutboundPort(),
                inventoryCommandOutboundPort());
      }
      return cachedOrderCheckoutApp;
    }
  }

  public static PaymentApplicationServiceV1 paymentApplicationService() {
    if (cachedPaymentApp != null) return cachedPaymentApp;

    synchronized (PlatformWiring.class) {
      if (cachedPaymentApp == null) {
        cachedPaymentApp =
            PaymentWiring.paymentApplicationService(
                orderQueryOutboundPort(),
                productQueryOutboundPort(),
                inventoryReservationQueryOutboundPort(),
                emojiQueryOutboundPort(),
                memeEmojiQueryOutboundPort());
      }
      return cachedPaymentApp;
    }
  }

  public static PaymentEventApplicationServiceV1 paymentEventApplicationService() {
    if (cachedPaymentEventApp != null) return cachedPaymentEventApp;

    synchronized (PlatformWiring.class) {
      if (cachedPaymentEventApp == null) {
        cachedPaymentEventApp =
            PaymentWiring.paymentEventApplicationService();
      }
      return cachedPaymentEventApp;
    }
  }

  public static PaymentQueryOutboundPortV1 paymentQueryOutboundPort(){
    if (cachedPaymentQueryOutboundPort != null) return cachedPaymentQueryOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedPaymentQueryOutboundPort == null) {
        cachedPaymentQueryOutboundPort = PaymentWiring.paymentQueryOutboundPort();
      }
      return cachedPaymentQueryOutboundPort;
    }
  }

  public static PaymentCommandOutboundPortV1 paymentCommandOutboundPort(){
    if (cachedPaymentCommandOutboundPort != null) return cachedPaymentCommandOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedPaymentCommandOutboundPort == null) {
        cachedPaymentCommandOutboundPort = PaymentWiring.paymentCommandOutboundPort();
      }
      return cachedPaymentCommandOutboundPort;
    }
  }

  public static PaymentRefundOutboundPortV1 paymentRefundOutboundPort() {
    if (cachedPaymentRefundOutboundPort != null) {
      return cachedPaymentRefundOutboundPort;
    }

    synchronized (PlatformWiring.class) {
      if (cachedPaymentRefundOutboundPort == null) {
        cachedPaymentRefundOutboundPort = PaymentWiring.paymentRefundOutboundPort();
      }
      return cachedPaymentRefundOutboundPort;
    }
  }

  public static PaymentProviderGatewayServiceV1 paymentProviderGatewayService() {
    if (cachedPaymentProviderGatewayService != null) return cachedPaymentProviderGatewayService;

    synchronized (PlatformWiring.class) {
      if (cachedPaymentProviderGatewayService == null) {
        cachedPaymentProviderGatewayService = PaymentWiring.paymentProviderGatewayService();
      }
      return cachedPaymentProviderGatewayService;
    }
  }

  public static MemeApplicationServiceV1 memeApplicationService(){
    if (cachedMemeApplicationService != null)
      return cachedMemeApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedMemeApplicationService == null) {
        cachedMemeApplicationService = MemeWiring.applicationService(userQueryOutboundPort());
      }
      return cachedMemeApplicationService;
    }
  }

  public static MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort() {
    if (cachedMemeEmojiQueryOutboundPort != null)
      return cachedMemeEmojiQueryOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedMemeEmojiQueryOutboundPort == null) {
        cachedMemeEmojiQueryOutboundPort = MemeEmojiWiring.queryOutboundPort();
      }
      return cachedMemeEmojiQueryOutboundPort;
    }
  }

  public static MemeEmojiApplicationServiceV1 memeEmojiApplicationService() {
    if (cachedMemeEmojiApplicationService != null)
      return cachedMemeEmojiApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedMemeEmojiApplicationService == null) {
        var memeQueryOutboundPort = MemeWiring.queryOutboundPort();
        var emojiQueryOutboundPort = EmojiWiring.queryOutboundPort();
        var userQueryOutboundPort = userQueryOutboundPort();
        var fileOutboundPort = fileOutboundPort();
        var paymentCommandOutboundPort = paymentCommandOutboundPort();
        var paymentProviderGatewayService = paymentProviderGatewayService();
        var notificationCommandOutboundPort = notificationCommandOutboundPort();
        var catalogOutboxOutboundPort = catalogOutboxOutboundPort();

        cachedMemeEmojiApplicationService = MemeEmojiWiring.applicationService(
            memeQueryOutboundPort,
            emojiQueryOutboundPort,
            userQueryOutboundPort,
            fileOutboundPort,
            paymentCommandOutboundPort,
            paymentProviderGatewayService,
            notificationCommandOutboundPort,
            catalogOutboxOutboundPort);
      }
      return cachedMemeEmojiApplicationService;
    }
  }

  public static EmojiApplicationServiceV1 emojiApplicationService(){
    if (cachedEmojiApplicationService != null)
      return cachedEmojiApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedEmojiApplicationService == null) {
        cachedEmojiApplicationService = EmojiWiring.applicationService(
            userQueryOutboundPort(), fileOutboundPort(),
            notificationCommandOutboundPort(), catalogOutboxOutboundPort());
      }
      return cachedEmojiApplicationService;
    }
  }

  public static EmojiQueryOutboundPortV1 emojiQueryOutboundPort(){
    if (cachedEmojiQueryOutboundPort != null)
      return cachedEmojiQueryOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedEmojiQueryOutboundPort == null) {
        cachedEmojiQueryOutboundPort = EmojiWiring.queryOutboundPort();
      }
      return cachedEmojiQueryOutboundPort;
    }
  }

  public static NotificationCommandOutboundPortV1 notificationCommandOutboundPort() {
    if (cachedNotificationCommandOutboundPort != null)
      return cachedNotificationCommandOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedNotificationCommandOutboundPort == null) {
        cachedNotificationCommandOutboundPort = NotificationWiring.commandOutboundPort();
      }
      return cachedNotificationCommandOutboundPort;
    }
  }

  public static PromotionApplicationServiceV1 promotionApplicationService() {
    if (cachedPromotionApplicationService != null)
      return cachedPromotionApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedPromotionApplicationService == null) {
        cachedPromotionApplicationService =
            PromotionWiring.applicationService(
                userQueryOutboundPort(),
                productQueryOutboundPort(),
                memeEmojiQueryOutboundPort(),
                emojiQueryOutboundPort(),
                orderQueryOutboundPort(),
                paymentCommandOutboundPort(),
                paymentProviderGatewayService(),
                notificationCommandOutboundPort());
      }
      return cachedPromotionApplicationService;
    }
  }

  public static PromotionRetentionApplicationServiceV1 promotionRetentionApplicationService() {
    if (cachedPromotionRetentionApplicationService != null)
      return cachedPromotionRetentionApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedPromotionRetentionApplicationService == null) {
        cachedPromotionRetentionApplicationService =
            PromotionWiring.applicationRetentionService();
      }
      return cachedPromotionRetentionApplicationService;
    }
  }

  public static ProcessPromotionScheduleApplicationServiceV1
      processPromotionScheduleApplicationService() {
    if (cachedProcessPromotionScheduleApplicationService != null)
      return cachedProcessPromotionScheduleApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedProcessPromotionScheduleApplicationService == null) {
        cachedProcessPromotionScheduleApplicationService =
            PromotionWiring.processScheduleApplicationService(
                productQueryOutboundPort(),
                memeEmojiQueryOutboundPort(),
                emojiQueryOutboundPort(),
                orderQueryOutboundPort(),
                notificationCommandOutboundPort());
      }
      return cachedProcessPromotionScheduleApplicationService;
    }
  }

  public static ProcessDailyPromotionPerformanceApplicationServiceV1
      processDailyPromotionPerformanceApplicationService() {
    if (cachedProcessDailyPromotionPerformanceApplicationService != null) {
      return cachedProcessDailyPromotionPerformanceApplicationService;
    }

    synchronized (PlatformWiring.class) {
      if (cachedProcessDailyPromotionPerformanceApplicationService == null) {
        cachedProcessDailyPromotionPerformanceApplicationService =
            PromotionWiring.processDailyPerformanceApplicationService(
                productQueryOutboundPort(),
                memeEmojiQueryOutboundPort(),
                emojiQueryOutboundPort(),
                orderQueryOutboundPort());
      }
      return cachedProcessDailyPromotionPerformanceApplicationService;
    }
  }

  public static PromotionQueryOutboundPortV1 promotionQueryOutboundPort() {
    if (cachedPromotionQueryOutboundPort != null)
      return cachedPromotionQueryOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedPromotionQueryOutboundPort == null) {
        cachedPromotionQueryOutboundPort = PromotionWiring.queryOutboundPort();
      }
      return cachedPromotionQueryOutboundPort;
    }
  }

  public static PostApplicationServiceV1 postApplicationService() {
    if (cachedPostApplicationService != null)
      return cachedPostApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedPostApplicationService == null) {
        cachedPostApplicationService =
            PostWiring.applicationService(
                userQueryOutboundPort(),
                fileOutboundPort(),
                CommentWiring.queryService(),
                reactionQueryService(),
                memeEmojiQueryOutboundPort(),
                emojiQueryOutboundPort());
      }
      return cachedPostApplicationService;
    }
  }

  public static PostQueryOutboundPortV1 postQueryOutboundPort() {
    if (cachedPostQueryOutboundPort != null)
      return cachedPostQueryOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedPostQueryOutboundPort == null) {
        cachedPostQueryOutboundPort = PostWiring.queryOutboundPort();
      }
      return cachedPostQueryOutboundPort;
    }
  }

  public static CommentApplicationServiceV1 commentApplicationService() {
    if (cachedCommentApplicationService != null)
      return cachedCommentApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedCommentApplicationService == null) {
        cachedCommentApplicationService =
            CommentWiring.applicationService(
                PostWiring.queryOutboundPort(),
                PostWiring.commandOutboundPort(),
                userQueryOutboundPort());
      }
      return cachedCommentApplicationService;
    }
  }

  public static ReplyApplicationServiceV1 replyApplicationService() {
    if (cachedReplyApplicationService != null)
      return cachedReplyApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedReplyApplicationService == null) {
        cachedReplyApplicationService =
            CommentWiring.replyApplicationService(
                PostWiring.queryOutboundPort(),
                PostWiring.commandOutboundPort(),
                userQueryOutboundPort());
      }
      return cachedReplyApplicationService;
    }
  }

  public static CommentQueryOutboundPortV1 commentQueryOutboundPort() {
    if (cachedCommentQueryOutboundPort != null)
      return cachedCommentQueryOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedCommentQueryOutboundPort == null) {
        cachedCommentQueryOutboundPort = CommentWiring.queryOutboundPort();
      }
      return cachedCommentQueryOutboundPort;
    }
  }

  public static ReactionQueryServiceV1 reactionQueryService() {
    if (cachedReactionQueryService != null)
      return cachedReactionQueryService;

    synchronized (PlatformWiring.class) {
      if (cachedReactionQueryService == null) {
        cachedReactionQueryService = ReactionWiring.queryService();
      }
      return cachedReactionQueryService;
    }
  }

  public static ReactionCleanupApplicationServiceV1 reactionCleanupApplicationService() {
    if (cachedReactionCleanupApplicationService != null)
      return cachedReactionCleanupApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedReactionCleanupApplicationService == null) {
        cachedReactionCleanupApplicationService = ReactionWiring.cleanupApplicationService();
      }
      return cachedReactionCleanupApplicationService;
    }
  }

  public static ReactionApplicationServiceV1 reactionApplicationService() {
    if (cachedReactionApplicationService != null)
      return cachedReactionApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedReactionApplicationService == null) {
        cachedReactionApplicationService =
            ReactionWiring.applicationService(
                userQueryOutboundPort(),
                postQueryOutboundPort(),
                PostWiring.commandOutboundPort(),
                commentQueryOutboundPort(),
                CommentWiring.commandOutboundPort(),
                memeEmojiQueryOutboundPort(),
                emojiQueryOutboundPort());
      }
      return cachedReactionApplicationService;
    }
  }

  public static CartApplicationServiceV1 cartApplicationService() {
    if (cachedCartApplicationService != null)
      return cachedCartApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedCartApplicationService == null) {
        cachedCartApplicationService =
            CartWiring.applicationService(
                userQueryOutboundPort(),
                productQueryOutboundPort(),
                emojiQueryOutboundPort(),
                memeEmojiQueryOutboundPort()
            );
      }
      return cachedCartApplicationService;
    }
  }

  public static CartQueryOutboundPortV1 cartQueryOutboundPort() {
    if (cachedCartQueryOutboundPort != null) return cachedCartQueryOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedCartQueryOutboundPort == null) {
        cachedCartQueryOutboundPort = CartWiring.queryOutboundPort();
      }
      return cachedCartQueryOutboundPort;
    }
  }

  public static CommerceCatalogApplicationServiceV1 catalogApplicationService() {
    if (cachedCatalogApplicationService != null) return cachedCatalogApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedCatalogApplicationService == null) {
        cachedCatalogApplicationService = CatalogWiring.applicationService();
      }
      return cachedCatalogApplicationService;
    }
  }

  public static CommerceCatalogOutboxOutboundPortV1 catalogOutboxOutboundPort() {
    if (cachedCatalogOutboxOutboundPort != null) return cachedCatalogOutboxOutboundPort;

    synchronized (PlatformWiring.class) {
      if (cachedCatalogOutboxOutboundPort == null) {
        cachedCatalogOutboxOutboundPort = CommerceCatalogOutboxWiring.outboundPort();
      }
      return cachedCatalogOutboxOutboundPort;
    }
  }

  public static MyPageApplicationServiceV1 myPageApplicationService(){
    if (cachedMyPageApplicationService != null) return cachedMyPageApplicationService;

    synchronized (PlatformWiring.class) {
      if (cachedMyPageApplicationService == null) {
        cachedMyPageApplicationService = MyPageWiring.applicationService(
            userQueryOutboundPort(),
            productQueryOutboundPort(),
            emojiQueryOutboundPort(),
            memeEmojiQueryOutboundPort(),
            cartQueryOutboundPort(),
            promotionQueryOutboundPort(),
            orderQueryOutboundPort());
      }
      return cachedMyPageApplicationService;
    }
  }
}


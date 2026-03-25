package com.memecommerce.payment.infra.constants;

public final class TossPaymentsConstants {
  private TossPaymentsConstants() {}

  // Base
  public static final String DEFAULT_BASE_URL = "https://api.tosspayments.com";

  // Paths
  public static final String PATH_CONFIRM = "/v1/payments/confirm";
  public static final String PATH_CANCEL_FMT = "/v1/payments/%s/cancel";

  // Headers
  public static final String HEADER_AUTHORIZATION = "Authorization";
  public static final String HEADER_CONTENT_TYPE = "Content-Type";
  public static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";
  public static final String CONTENT_TYPE_JSON = "application/json";

  // Internal meta fields in parsed response
  public static final String META_HTTP_STATUS = "_httpStatus";
  public static final String META_RAW = "_raw";
  public static final String META_PARSE_ERROR = "_parseError";

  // Common Toss error fields (when non-2xx)
  public static final String FIELD_CODE = "code";
  public static final String FIELD_MESSAGE = "message";

  // ===== Toss Payment response fields =====
  public static final String FIELD_PAYMENT_KEY = "paymentKey";
  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_AMOUNT = "amount";
  public static final String FIELD_CURRENCY = "currency";
  public static final String FIELD_METHOD = "method";
  public static final String FIELD_COUNTRY = "country";

  // confirm response extras
  public static final String FIELD_RECEIPT = "receipt";
  public static final String FIELD_APPROVED_AT = "approvedAt";

  // ===== Toss cancel fields =====
  public static final String FIELD_CANCELS = "cancels";
  public static final String FIELD_CANCEL_REASON = "cancelReason";
  public static final String FIELD_CANCELED_AT = "canceledAt";
  public static final String FIELD_CANCEL_AMOUNT = "cancelAmount";
  public static final String FIELD_TAX_FREE_AMOUNT = "taxFreeAmount";
  public static final String FIELD_CANCEL_STATUS = "cancelStatus";
}

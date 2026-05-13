package com.memecommerce.payment.infra.toss.service;

import static com.memecommerce.payment.infra.constants.TossPaymentsConstants.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.port.service.PaymentProviderServiceV1;
import com.memecommerce.payment.port.usecase.command.provider.toss.CancelTossPaymentCommand;
import com.memecommerce.payment.port.usecase.command.provider.toss.ConfirmTossPaymentCommand;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import com.memecommerce.platform.core.json.JsonNodes;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class TossPaymentServiceImplV1 implements PaymentProviderServiceV1 {

  private static final String STATUS_FAILED = "FAILED";

  private final TossPaymentsClient http;

  @Override
  public ConfirmProviderResult confirm(ConfirmTossPaymentCommand command) {
    ObjectNode resp;
    try {
      resp = http.confirm(command.getPaymentKey(), command.getOrderId(), command.getAmount());
    } catch (Exception e) {
      // PG Í≤∞Ï†úÎ•??§Ìå®?òÎçî?ºÎèÑ ?ÑÎ°ú?∏Ïä§??ÏßÑÌñâ???òÏñ¥?ºÌï®. -> Payment ?úÎ≤Ñ ?¥Î???Í∏∞Î°ù???òÏñ¥?ºÌï®.
      return new ConfirmProviderResult(
          PaymentProvider.TOSS.getCode(),
          command.getPaymentKey(),
          "",
          "",
          STATUS_FAILED,
          command.getAmount(),
          command.getCurrency(),
          ""
      );
    }

    return new ConfirmProviderResult(
        PaymentProvider.TOSS.getCode(),
        command.getPaymentKey(),
        JsonNodes.text(resp, FIELD_RECEIPT),
        JsonNodes.text(resp, FIELD_APPROVED_AT),
        JsonNodes.text(resp, FIELD_STATUS),
        JsonNodes.longOrNull(resp, FIELD_AMOUNT),
        JsonNodes.text(resp, FIELD_CURRENCY),
        JsonNodes.text(resp, FIELD_METHOD)
    );
  }

  @Override
  public RefundProviderResult cancel(CancelTossPaymentCommand cmd) {
    // 1) ?ëÎãµ Íµ¨Ï°∞ ?†Ïñ∏
    final ObjectNode resp;

    // 2) PG?¨Ïóê cancel ?îÏ≤≠
    try {
      resp = http.cancel(
          cmd.getPaymentKey(),
          cmd.getCancelAmount().longValue(),
          cmd.getCancelReason(),
          cmd.getIdempotencyKey()
      );
    } catch (Exception e) {
      throw new RuntimeException("TOSS cancel call failed: " + e.getMessage(), e);
    }

    // 3) ?ëÎãµ Íµ¨Ï°∞??httpStatus ?∞Î•∏ Î∂ÑÍ∏∞
    int httpStatus = JsonNodes.intOrDefault(resp, META_HTTP_STATUS, 0);
    if (httpStatus / 100 != 2) {
      String code = resp.path(FIELD_CODE).asText("");
      String message = resp.path(FIELD_MESSAGE).asText("");
      String raw = resp.path(META_RAW).asText("");
      String parseError = resp.path(META_PARSE_ERROR).asText("");

      throw new RuntimeException(
          "TOSS cancel rejected. httpStatus=" + httpStatus +
              (code.isBlank() ? "" : ", code=" + code) +
              (message.isBlank() ? "" : ", message=" + message) +
              (parseError.isBlank() ? "" : ", parseError=" + parseError) +
              (raw.isBlank() ? "" : ", raw=" + raw)
      );
    }

    // 4) (?ïÏÉÅ 2xx) cancels[]?êÏÑú "?¥Î≤à Ï∑®ÏÜåÍ±? Ï∂îÏ∂ú, ?¨Îü¨ Í±¥Ïùº ?? ?òÎ?Í∞Ä ?àÏùå.
    //   Í∞Ä??ÎßàÏ?Îß??êÏÜåÎ•??¥Î≤à ?îÏ≤≠??Í≤∞Í≥ºÎ°?Í∞ÑÏ£º(?¥ÏòÅ?êÏÑú Í∞Ä???îÌïú ?àÏ†Ñ??Í∏∞Î≥∏Í∞?
    JsonNode cancels = resp.path(FIELD_CANCELS);
    JsonNode lastCancel = JsonNodes.lastArrayElement(cancels);
    if (lastCancel == null || lastCancel.isMissingNode() || lastCancel.isNull()) {
      throw new RuntimeException(
          "TOSS cancel succeeded (2xx) but cancels[] is missing. resp=" + resp);
    }

    // 5) ?ëÎãµ Î∞òÌôò
    return RefundProviderResult.of(
        PaymentProvider.TOSS.getCode(),
        JsonNodes.text(resp, FIELD_PAYMENT_KEY),
        JsonNodes.text(resp, FIELD_ORDER_ID),
        JsonNodes.text(resp, FIELD_CURRENCY),
        JsonNodes.text(resp, FIELD_METHOD),
        JsonNodes.text(resp, FIELD_STATUS),
        JsonNodes.text(resp, FIELD_COUNTRY),

        lastCancel.path(FIELD_CANCEL_REASON).asText(""),
        JsonNodes.offsetDateTimeOrNull(lastCancel.path(FIELD_CANCELED_AT)),
        lastCancel.path(FIELD_CANCEL_AMOUNT).isNumber() ? lastCancel.path(FIELD_CANCEL_AMOUNT).asLong() : null,
        lastCancel.path(FIELD_TAX_FREE_AMOUNT).isNumber() ? lastCancel.path(FIELD_TAX_FREE_AMOUNT).asLong() : null,
        lastCancel.path(FIELD_CANCEL_STATUS).asText("")
    );
  }
}

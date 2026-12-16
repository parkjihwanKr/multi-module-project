"""Time-sale control-plane policy. No AWS calls or wall-clock reads here."""
from datetime import datetime, timezone
from hashlib import sha256

PREPARE_SECONDS = 20 * 60
CLOSED_STATUSES = {"CANCELLED", "CANCELED", "DELETED", "ENDED", "REJECTED"}
TERMINAL_ORDERS = {"CANCELED", "CANCELLED", "EXPIRED", "REFUNDED", "REJECTED"}


def epoch(value):
    if isinstance(value, (int, float)) or str(value).isdigit():
        return int(value) // 1000
    return int(datetime.fromisoformat(str(value).replace("Z", "+00:00")).timestamp())


def phase(campaign, now, ready, paid, outstanding):
    """Closing admissions is irreversible; drain is independent of sale end."""
    if campaign.get("phase") == "CLOSED":
        return "CLOSED"
    start, end = epoch(campaign["startAt"]), epoch(campaign["endAt"])
    limit = campaign.get("salesLimit")
    closing = (campaign.get("phase") == "DRAINING"
               or campaign.get("promotionStatus") in CLOSED_STATUSES or now >= end
               or (limit is not None and paid >= int(limit)))
    if closing:
        return "DRAINING" if outstanding else "CLOSED"
    if now < start - PREPARE_SECONDS:
        return "SCHEDULED"
    if not ready:
        return "PREPARING"
    return "READY" if now < start else "ACTIVE"


def accepting(campaign, now):
    return (campaign.get("phase") == "ACTIVE"
            and epoch(campaign["startAt"]) <= now < epoch(campaign["endAt"])
            and campaign.get("promotionStatus") in {"ACTIVE", "COMING_SOON"})


def fingerprint(body):
    import json
    return sha256(json.dumps(body, sort_keys=True, separators=(",", ":")).encode()).hexdigest()


def new_binding(sub, key, body, campaign, now):
    if not sub or not key:
        raise ValueError("Authenticated subject and idempotency key are required")
    return {"id": f"REQUEST#{sub}#{key}", "kind": "WORK", "sub": sub,
            "requestId": key, "fingerprint": fingerprint(body), "createdAt": now,
            "campaignId": campaign["promotionId"], "targetType": campaign["targetType"],
            "pendingCampaignId": campaign["promotionId"],
            "targetId": campaign["targetId"], "quantity": int(body.get("quantity", 1)),
            "status": "PENDING", "route": "BURST"}


def verified_paid(order, payment, outboxes):
    # Payment approval alone precedes Order/entitlement propagation in this application.
    return (order.get("status") in {"PAID", "FULFILLMENT_REQUESTED", "SHIPPING", "COMPLETED", "CONFIRMED"}
            and payment.get("status") == "SUCCEEDED" and bool(outboxes)
            and all(row.get("status") == "DONE" for row in outboxes))

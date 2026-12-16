"""1/10/50/100 RPS intake, multiple buyers, eventual order verification. No payment calls."""
import argparse
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from functools import lru_cache
import json
import math
from pathlib import Path
import random
import sys
import time
from urllib.error import HTTPError, URLError
from urllib.parse import quote, urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener
import uuid


# The order API takes the Emoji ID (Catalog sourceId). It builds the Catalog key itself.
DEFAULT_ITEM_ID = "2025b2bd-39f5-4965-9a55-d4658642f373"
DEFAULT_UNIT_PRICE = "10"
ORDER_PATHS = {"prepare": "/prepare", "burst": "/burst/prepare"}


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, request, fp, code, message, headers, new_url):
        return None


@lru_cache(maxsize=1)
def tls_context():
    import ssl
    return ssl.create_default_context()


def request_json(method, url, cookie, payload=None, key=None, timeout=30):
    from urllib.request import HTTPSHandler

    headers = {"Cookie": cookie, "Content-Type": "application/json"}
    if key:
        headers["Idempotency-Key"] = key
    body = None if payload is None else json.dumps(payload).encode("utf-8")
    try:
        opener = build_opener(NoRedirect(), HTTPSHandler(context=tls_context()))
        with opener.open(Request(url, body, headers, method=method), timeout=timeout) as response:
            status, raw = response.status, response.read()
    except HTTPError as failure:
        status, raw = failure.code, failure.read()
    except (URLError, TimeoutError, OSError):
        return 0, {}
    try:
        return status, json.loads(raw)
    except (ValueError, UnicodeDecodeError):
        return status, {}


def data(body):
    value = body.get("data", {}) if isinstance(body, dict) else {}
    return value if isinstance(value, dict) else {}


def percentiles(values):
    values = sorted(values)
    return {"samples": len(values), "meanMs": sum(values) / len(values) if values else None, **{
        label: values[math.ceil(len(values) * fraction) - 1] if values else None
        for label, fraction in (("p50Ms", .50), ("p95Ms", .95), ("p99Ms", .99), ("maxMs", 1))}}


def read_actors(path, total, offset=0):
    actors = json.loads(Path(path).read_text(encoding="utf-8-sig"))
    if not isinstance(actors, list) or len(actors) < offset + total:
        raise ValueError(f"At least {total} eligible, distinct buyers are required; buyers are not reused.")
    selected = actors[offset:offset + total]
    for field in ("sub", "cookie"):
        values = [actor.get(field, "") for actor in selected]
        if any(not isinstance(value, str) or not value.strip() or "\n" in value or "\r" in value for value in values):
            raise ValueError(f"Each actor requires a nonempty {field} without line breaks.")
        if len(set(values)) != total:
            raise ValueError(f"Duplicate actor {field}; a buyer must not order the same item repeatedly.")
    return selected


def prepare_payload(order_path, item, unit_price):
    line = {"targetType": "EMOJI", "quantity": 1, "unitPrice": unit_price}
    if order_path == "prepare":
        return {"items": [{**line, "targetId": item}], "useProfileShippingInfo": False}
    return {**line, "emojiItemId": item}


def submit(index, actor, args, payload, started):
    key = str(uuid.uuid4())
    sent = time.monotonic() - started
    record = {"actorIndex": index, "key": key, "requestId": key,
              "sentMs": sent * 1000, "dispatchLagMs": (sent - index / args.rate) * 1000,
              "attempts": [], "postResponses": [], "accepted": False, "orderVerified": False,
              "terminal": None, "pollCalls": 0}
    path = ORDER_PATHS[args.order_path]
    for attempt in range(args.intake_attempts):
        attempt_started = time.monotonic()
        status, body = request_json("POST", args.api.rstrip("/") + path,
                                    actor["cookie"], payload, key, args.request_timeout)
        response_at = time.monotonic()
        record["attempts"].append(status)
        record["postResponses"].append({"status": status, "elapsedMs": (response_at - attempt_started) * 1000})
        received = data(body)
        if args.order_path == "prepare":
            order_id = received.get("orderId")
            if status == 200 and isinstance(order_id, str) and order_id and received.get("idempotencyKey") == key:
                record.update(accepted=True, acceptedMs=(response_at - started) * 1000, orderId=order_id)
                break
        elif status == 202 and received.get("requestId") == key:
            record.update(accepted=True, acceptedMs=(response_at - started) * 1000)
            break
        if status not in (0, 409, 429) and status < 500:
            record["terminal"] = "INTAKE_REJECTED"
            break
        if attempt + 1 < args.intake_attempts:
            time.sleep(random.uniform(0, min(1, .1 * 2 ** attempt)))
    return record


def verify_orders(records, actors, args, started, save, deadline=None):
    strict_deadline = deadline is not None
    if deadline is None:
        deadline = time.monotonic() + args.observation_seconds
    pending = [record for record in records if record["terminal"] is None
               and (args.order_path == "burst" or record.get("orderId"))]
    next_call = time.monotonic()
    while pending and time.monotonic() < deadline:
        for record in list(pending):
            if time.monotonic() >= deadline:
                break
            time.sleep(max(0, min(next_call, deadline) - time.monotonic()))
            if time.monotonic() >= deadline:
                break
            next_call = time.monotonic() + 1 / args.poll_rps
            cookie = actors[record["actorIndex"]]["cookie"]
            timeout = min(args.request_timeout, max(.01, deadline - time.monotonic()))
            if not record.get("orderId"):
                url = args.api.rstrip("/") + ORDER_PATHS["burst"] + "/queue/" + quote(record["requestId"], safe="")
                status, body = request_json("GET", url, cookie, timeout=timeout)
                record["pollCalls"] += 1
                observed_at = time.monotonic()
                if strict_deadline and observed_at > deadline:
                    break
                state = data(body)
                record["lastStatusHttp"] = status
                if status == 200 and state.get("requestId") == record["requestId"]:
                    queue_status = state.get("status")
                    if queue_status in ("PENDING", "PUBLISHING", "QUEUED", "PROCESSING", "FAILED", "SUCCEEDED"):
                        record["lastQueueStatus"] = queue_status
                    if queue_status == "FAILED":
                        record.update(terminal="FAILED", terminalMs=(observed_at - started) * 1000)
                        pending.remove(record)
                    elif queue_status == "SUCCEEDED" and state.get("orderId"):
                        record["orderId"] = state["orderId"]
                        record["queueSucceededMs"] = (observed_at - started) * 1000
                continue
            status, body = request_json("GET", args.read_api.rstrip("/") + "/" + quote(record["orderId"], safe=""), cookie, timeout=timeout)
            record["pollCalls"] += 1
            observed_at = time.monotonic()
            if strict_deadline and observed_at > deadline:
                break
            order = data(body)
            record["lastOrderHttp"] = status
            if status == 200 and order.get("id", order.get("orderId")) == record["orderId"] and order.get("idempotencyKey") == record["key"]:
                record.update(orderVerified=True, terminal="SUCCEEDED", terminalMs=(observed_at - started) * 1000)
                pending.remove(record)
        save()


def summarize(records, args):
    total = args.rate * args.seconds
    verified = [record for record in records if record["orderVerified"]]
    complete_ms = max((record.get("terminalMs", 0) for record in records), default=0)
    all_verified = len(verified) == total
    accepted = sum(record["accepted"] for record in records)
    rejected = sum(record["terminal"] == "INTAKE_REJECTED" for record in records)
    failed = sum(record["terminal"] == "FAILED" for record in records)
    unresolved = sum(record["terminal"] is None for record in records)
    sent = len(records)
    status_counts = {}
    for record in records:
        for status in record["attempts"]:
            status_counts[str(status)] = status_counts.get(str(status), 0) + 1
    per_second = {}
    for record in records:
        second = int(record["sentMs"] // 1000)
        per_second[second] = per_second.get(second, 0) + 1
    schedule_met = len(records) == total and all(per_second.get(second, 0) == args.rate for second in range(args.seconds))
    return {"targetRps": args.rate, "durationSeconds": args.seconds,
            "plannedRequests": total, "sentRequests": len(records), "sentPerSecond": per_second,
            "dispatchLag": percentiles([record["dispatchLagMs"] for record in records]),
            "intakeAccepted": accepted,
            "httpAttemptStatusCounts": status_counts,
            "intakeAcceptedPercent": accepted / sent * 100 if sent else None,
            "orderVerifiedPercent": len(verified) / sent * 100 if sent else None,
            "confirmedFailurePercent": (failed + rejected) / sent * 100 if sent else None,
            "unresolvedPercent": unresolved / sent * 100 if sent else None,
            "intakeHttpAttempts": sum(len(record["attempts"]) for record in records),
            "orderVerified": len(verified), "unresolved": unresolved,
            "businessFailed": failed, "intakeRejected": rejected,
            "scheduleMet": schedule_met, "allOrdersVerified": all_verified,
            "acceptedLatency": percentiles([record["acceptedMs"] - record["sentMs"] for record in records if record["accepted"]]),
            "httpResponseLatency": percentiles([response["elapsedMs"] for record in records
                                                for response in record.get("postResponses", []) if response["status"]]),
            "acceptedToQueueSucceededLatency": percentiles([
                record["queueSucceededMs"] - record["acceptedMs"] for record in records
                if record["accepted"] and "queueSucceededMs" in record]),
            "acceptedToOrderVerifiedLatency": percentiles([
                record["terminalMs"] - record["acceptedMs"] for record in verified if record["accepted"]]),
            "orderVerifiedLatency": percentiles([record["terminalMs"] - record["sentMs"] for record in verified]),
            "allOrdersVerifiedMs": complete_ms if all_verified else None,
            "observedCompletionRps": total / (complete_ms / 1000) if all_verified and complete_ms else None,
            "costEstimateUsd": None, "minimumCostValidated": False,
            "notes": "Completion includes polling delay. Input RPS differs from consumption RPS. Cost requires measured usage and regional pricing; this run alone cannot prove a minimum."}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rate", type=int, choices=(1, 10, 50, 100, 200), default=100)
    parser.add_argument("--seconds", type=int, default=1)
    parser.add_argument("--api")
    parser.add_argument("--read-api")
    parser.add_argument("--order-path", choices=ORDER_PATHS, default="burst")
    parser.add_argument("--actors")
    parser.add_argument("--actor-offset", type=int, default=0)
    parser.add_argument("--item", default=DEFAULT_ITEM_ID)
    parser.add_argument("--unit-price", default=DEFAULT_UNIT_PRICE)
    parser.add_argument("--intake-attempts", type=int, default=3)
    parser.add_argument("--request-timeout", type=float, default=30)
    parser.add_argument("--observation-seconds", type=float, default=600)
    parser.add_argument("--deadline-from-first-post", action="store_true",
                        help="Use observation seconds as the end-to-end deadline from the first actual POST.")
    parser.add_argument("--poll-rps", type=float, default=20)
    parser.add_argument("--workers", type=int, default=256)
    parser.add_argument("--output", default="cost-optimizer-load-result.json")
    parser.add_argument("--warmup-rejection", action="store_true",
                        help="Require one HTTP 400 validation rejection on the burst intake before measuring.")
    parser.add_argument("--preview", action="store_true")
    args = parser.parse_args()
    if min(args.seconds, args.intake_attempts, args.request_timeout, args.observation_seconds, args.poll_rps, args.workers) <= 0:
        parser.error("Durations, attempts, polling rate and workers must be positive.")
    total = args.rate * args.seconds
    if args.actor_offset < 0:
        parser.error("Actor offset cannot be negative.")
    if args.warmup_rejection and args.order_path != "burst":
        parser.error("--warmup-rejection requires the burst order path.")
    if args.preview:
        print(json.dumps({"rate": args.rate, "seconds": args.seconds, "requests": total,
                          "requiredDistinctEligibleBuyers": total, "itemId": args.item,
                          "unitPrice": args.unit_price, "intakePath": ORDER_PATHS[args.order_path],
                          "networkCalls": 0}))
        return
    if not all((args.api, args.read_api, args.actors)):
        parser.error("--api, --read-api and --actors are required for live requests.")
    for url in (args.api, args.read_api):
        parsed = urlsplit(url)
        if parsed.scheme != "https" or not parsed.hostname or parsed.username or parsed.password or parsed.query or parsed.fragment:
            parser.error("Use HTTPS API base URLs without embedded credentials, query or fragment.")
    try:
        # Load the trust store before scheduling workers so concurrent POSTs share it.
        tls_context()
    except (ImportError, OSError) as failure:
        parser.error(f"Python cannot load HTTPS support: {failure}. Use a Python environment where 'import ssl' succeeds.")

    output = Path(args.output)
    if output.exists():
        parser.error("Output already exists; choose a new result path.")
    actors = read_actors(args.actors, total, args.actor_offset)
    payload = prepare_payload(args.order_path, args.item, args.unit_price)
    records = []
    report = {"schemaVersion": 1,
              "api": args.api, "readApi": args.read_api, "intakePath": ORDER_PATHS[args.order_path], "item": args.item,
              "unitPrice": args.unit_price, "requests": records}
    if args.warmup_rejection:
        key = str(uuid.uuid4())
        warmup_at = datetime.now(timezone.utc).isoformat()
        warmup_started = time.monotonic()
        status, body = request_json("POST", args.api.rstrip("/") + ORDER_PATHS[args.order_path],
                                    actors[0]["cookie"], {**payload, "quantity": 0}, key, args.request_timeout)
        error = body.get("error") if isinstance(body, dict) else None
        rejected_as_expected = status == 400 and error == "VALID-ERROR"
        report["warmup"] = {"sentAtUtc": warmup_at, "idempotencyKey": key, "quantity": 0,
                            "httpStatus": status, "error": error,
                            "elapsedMs": (time.monotonic() - warmup_started) * 1000,
                            "rejectedAsExpected": rejected_as_expected}
        if not rejected_as_expected:
            output.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
            print(f"Warm-up expected HTTP 400 VALID-ERROR, received HTTP {status}. See {output}", file=sys.stderr)
            raise SystemExit(2)
    report["startedAtUtc"] = datetime.now(timezone.utc).isoformat()
    started = time.monotonic()
    deadline = None

    def save():
        report["summary"] = summary = summarize(records, args)
        if args.deadline_from_first_post and records:
            first_ms = min(record["sentMs"] for record in records)
            cutoff_ms = first_ms + args.observation_seconds * 1000
            accepted = sum(record.get("acceptedMs", math.inf) <= cutoff_ms for record in records)
            verified = sum(record["orderVerified"] and record["terminalMs"] <= cutoff_ms for record in records)
            summary["deadlineSeconds"] = args.observation_seconds
            summary["intakeAcceptedWithinDeadline"] = accepted
            summary["ordersVerifiedWithinDeadline"] = verified
            summary["deadlineMet"] = accepted == verified == summary["plannedRequests"]
        report["lastSavedAtUtc"] = datetime.now(timezone.utc).isoformat()
        output.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")

    try:
        with ThreadPoolExecutor(max_workers=args.workers) as pool:
            futures = []
            for index, actor in enumerate(actors):
                time.sleep(max(0, started + index / args.rate - time.monotonic()))
                futures.append(pool.submit(submit, index, actor, args, payload, started))
            for future in futures:
                records.append(future.result())
        if args.deadline_from_first_post:
            deadline = started + min(record["sentMs"] for record in records) / 1000 + args.observation_seconds
        save()
        verify_orders(records, actors, args, started, save, deadline)
    finally:
        save()
    print(json.dumps(report["summary"], ensure_ascii=False, indent=2))
    summary = report["summary"]
    if not (summary["allOrdersVerified"] and summary["scheduleMet"] and summary.get("deadlineMet", True)):
        raise SystemExit(1)


if __name__ == "__main__":
    main()

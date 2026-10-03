"""Hot deal intake load and DynamoDB capacity report. Python standard library only.

The load command writes real orders. It requires an explicit confirmation flag and
an authenticated dev API session. The report command only reads AWS metrics.
"""

import argparse
import concurrent.futures
import datetime as dt
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request
import uuid


METRICS = (
    "ConsumedReadCapacityUnits",
    "ConsumedWriteCapacityUnits",
    "ReadThrottleEvents",
    "WriteThrottleEvents",
    "ReadKeyRangeThroughputThrottleEvents",
    "WriteKeyRangeThroughputThrottleEvents",
    "ReadProvisionedThroughputThrottleEvents",
    "WriteProvisionedThroughputThrottleEvents",
    "ReadMaxOnDemandThroughputThrottleEvents",
    "WriteMaxOnDemandThroughputThrottleEvents",
    "ReadAccountLimitThrottleEvents",
    "WriteAccountLimitThrottleEvents",
    "TransactionConflict",
    "ConditionalCheckFailedRequests",
)


def aws_json(region, *args):
    result = subprocess.run(
        ["aws", *args, "--region", region, "--output", "json", "--no-cli-pager"],
        capture_output=True, text=True, check=False,
    )
    if result.returncode:
        raise RuntimeError(result.stderr.strip() or f"AWS CLI failed: {args[0]}")
    return json.loads(result.stdout)


def metric(region, table, name, start, end, index=None):
    dimensions = [f"Name=TableName,Value={table}"]
    if index:
        dimensions.append(f"Name=GlobalSecondaryIndexName,Value={index}")
    data = aws_json(
        region, "cloudwatch", "get-metric-statistics", "--namespace", "AWS/DynamoDB",
        "--metric-name", name, "--dimensions", *dimensions,
        "--start-time", start, "--end-time", end, "--period", "60", "--statistics", "Sum",
    )
    points = data.get("Datapoints", [])
    return (round(sum(point["Sum"] for point in points), 3),
            round(max((point["Sum"] / 60 for point in points), default=0), 3))


def report(args):
    start = dt.datetime.fromisoformat(args.start.replace("Z", "+00:00"))
    end = dt.datetime.fromisoformat(args.end.replace("Z", "+00:00"))
    if start.tzinfo is None or end.tzinfo is None or end <= start:
        raise ValueError("start/end must be timezone-aware ISO-8601 values and end must follow start")
    tables = {
        "commerceCatalog": args.commerce_catalog_table or f"memeowhub-commerce-catalog-{args.env}",
        "product": args.product_table or f"memeowhub-products-{args.env}",
        "order": args.order_table or f"memeowhub-orders-{args.env}",
        "orderOutbox": args.order_outbox_table or f"memeowhub-orders-outbox-{args.env}",
        "payment": args.payment_table or f"memeowhub-payments-{args.env}",
        "paymentOutbox": args.payment_outbox_table or f"memeowhub-payments-outbox-{args.env}",
        "inventory": args.inventory_table or f"memeowhub-inventories-{args.env}",
        "inventoryOutbox": args.inventory_outbox_table or f"memeowhub-inventory-outbox-{args.env}",
        "inventoryReservation": args.inventory_reservation_table or f"memeowhub-reservations-{args.env}",
        "inventoryReservationOutbox": args.inventory_reservation_outbox_table or f"memeowhub-reservations-outbox-{args.env}",
        "queueReceipt": args.queue_receipt_table or f"memeowhub-order-prepare-queue-{args.env}",
    }
    result = {"periodSeconds": 60, "start": args.start, "end": args.end, "resources": {}}
    for label, table in tables.items():
        description = aws_json(args.region, "dynamodb", "describe-table", "--table-name", table)["Table"]
        index_descriptions = {i["IndexName"]: i for i in description.get("GlobalSecondaryIndexes", [])}
        indexes = list(index_descriptions)
        for index in [None, *indexes]:
            key = label if index is None else f"{label}/{index}"
            resource = description if index is None else index_descriptions[index]
            throughput = resource.get("ProvisionedThroughput", {})
            row = {
                "table": table, "index": index,
                "billingMode": description.get("BillingModeSummary", {}).get("BillingMode", "PROVISIONED"),
                "configuredReadCapacityUnits": throughput.get("ReadCapacityUnits"),
                "configuredWriteCapacityUnits": throughput.get("WriteCapacityUnits"),
            }
            for name in METRICS:
                if index is not None and name in ("TransactionConflict", "ConditionalCheckFailedRequests"):
                    continue
                total, minute_average_peak = metric(args.region, table, name,
                                                    args.start, args.end, index)
                row[name] = total
                if name in ("ConsumedReadCapacityUnits", "ConsumedWriteCapacityUnits"):
                    row[name + "PeakMinuteAveragePerSecond"] = minute_average_peak
            result["resources"][key] = row
    print(json.dumps(result, ensure_ascii=False, indent=2))
    if args.require_activity and any(
        result["resources"][label]["ConsumedReadCapacityUnits"]
        + result["resources"][label]["ConsumedWriteCapacityUnits"] == 0
        for label in args.require_activity
    ):
        return 1
    if args.assert_clean and any(
        row.get(name, 0) > 0
        for row in result["resources"].values()
        for name in ("ReadThrottleEvents", "WriteThrottleEvents", "TransactionConflict")
    ):
        return 1
    return 0


def send_order(url, cookie, product_id, price, timeout, test_started):
    request_id = str(uuid.uuid4())
    body = json.dumps({
        "items": [{"targetId": product_id, "targetType": "PRODUCT",
                   "unitPrice": price, "quantity": 1}],
        "useProfileShippingInfo": True,
    }).encode("utf-8")
    request = urllib.request.Request(
        url, data=body, method="POST",
        headers={"Content-Type": "application/json", "Cookie": cookie,
                 "Idempotency-Key": request_id},
    )
    request_started = time.monotonic()
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return request_id, response.status, response.read().decode("utf-8"), request_started - test_started
    except urllib.error.HTTPError as exc:
        return request_id, exc.code, exc.read().decode("utf-8"), request_started - test_started
    except Exception as exc:
        return request_id, 0, str(exc), request_started - test_started


def get_order_status(url, cookie, request_id, timeout):
    request = urllib.request.Request(
        f"{url.rstrip('/')}/queue/{request_id}", headers={"Cookie": cookie}, method="GET")
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return request_id, json.load(response)["data"]["status"]
    except Exception:
        return request_id, "UNKNOWN"


def poll_results(args, cookie, request_ids):
    pending = set(request_ids)
    counts = {"SUCCEEDED": 0, "FAILED": 0}
    deadline = time.monotonic() + args.poll_seconds
    with concurrent.futures.ThreadPoolExecutor(max_workers=min(args.workers, 50)) as pool:
        while pending and time.monotonic() < deadline:
            results = pool.map(lambda request_id: get_order_status(
                args.url, cookie, request_id, args.timeout), list(pending))
            for request_id, status in results:
                if status in counts:
                    counts[status] += 1
                    pending.remove(request_id)
            if pending:
                time.sleep(min(5, max(0, deadline - time.monotonic())))
    print(json.dumps({"completedStatusCounts": counts, "pendingAtTimeout": len(pending)},
                     ensure_ascii=False, indent=2))
    return 0 if not pending and counts["FAILED"] == 0 else 1


def load(args):
    if not args.confirm_write_test:
        raise ValueError("Real order writes require --confirm-write-test")
    cookie = os.environ.get("ORDER_TEST_COOKIE", "")
    if not cookie:
        raise ValueError("Set ORDER_TEST_COOKIE to the authenticated Cookie header value")
    if not args.url.startswith("https://"):
        raise ValueError("--url must be an HTTPS queue intake endpoint")
    total = args.rate * args.seconds
    started = time.monotonic()
    futures = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as pool:
        for number in range(total):
            due = started + number / args.rate
            if due > time.monotonic():
                time.sleep(due - time.monotonic())
            futures.append(pool.submit(send_order, args.url, cookie, args.product_id,
                                       args.price, args.timeout, started))
        results = [future.result() for future in futures]
    counts = {}
    started_per_second = {}
    failures = []
    for request_id, status, body, request_started in results:
        counts[status] = counts.get(status, 0) + 1
        second = int(request_started)
        started_per_second[second] = started_per_second.get(second, 0) + 1
        if status != 202:
            failures.append({"requestId": request_id, "status": status, "body": body[:300]})
    print(json.dumps({"sent": total, "elapsedSeconds": round(time.monotonic() - started, 3),
                      "actualRequestsStartedPerSecond": started_per_second,
                      "httpStatusCounts": counts, "failures": failures[:20]},
                     ensure_ascii=False, indent=2))
    if args.poll_seconds > 0:
        completed = poll_results(args, cookie, [request_id for request_id, status, _, _ in results
                                                if status == 202])
        return 0 if counts.get(202, 0) == total and completed == 0 else 1
    return 0 if counts.get(202, 0) == total else 1


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    load_parser = sub.add_parser("load", help="Send a real hot deal order intake burst")
    load_parser.add_argument("--url", required=True, help="POST /v2/orders/prepare")
    load_parser.add_argument("--product-id", required=True)
    load_parser.add_argument("--price", required=True, help="Expected unit price as a string")
    load_parser.add_argument("--rate", type=int, default=100)
    load_parser.add_argument("--seconds", type=int, default=10)
    load_parser.add_argument("--workers", type=int, default=200)
    load_parser.add_argument("--timeout", type=int, default=30)
    load_parser.add_argument("--poll-seconds", type=int, default=0,
                             help="Poll accepted requests until all finish or timeout")
    load_parser.add_argument("--confirm-write-test", action="store_true")
    report_parser = sub.add_parser("report", help="Read DynamoDB table and GSI metrics")
    report_parser.add_argument("--env", default="dev")
    report_parser.add_argument("--region", default="ap-northeast-2")
    report_parser.add_argument("--start", required=True)
    report_parser.add_argument("--end", required=True)
    for name in ("commerce-catalog", "product", "order", "order-outbox", "payment",
                 "payment-outbox", "inventory", "inventory-outbox", "inventory-reservation",
                 "inventory-reservation-outbox"):
        report_parser.add_argument(f"--{name}-table")
    report_parser.add_argument("--queue-receipt-table")
    report_parser.add_argument("--assert-clean", action="store_true")
    report_parser.add_argument("--require-activity", nargs="+", choices=(
        "commerceCatalog", "product", "order", "orderOutbox", "payment",
        "paymentOutbox", "inventory", "inventoryOutbox", "inventoryReservation",
        "inventoryReservationOutbox", "queueReceipt"),
        help="Fail if any named base table has no reads or writes in the window")
    args = parser.parse_args()
    if args.command == "load" and (args.rate <= 0 or args.seconds <= 0
                                   or args.workers <= 0 or args.poll_seconds < 0):
        parser.error("rate, seconds and workers must be positive; poll-seconds cannot be negative")
    try:
        return load(args) if args.command == "load" else report(args)
    except (ValueError, RuntimeError) as exc:
        parser.exit(2, f"error: {exc}\n")


if __name__ == "__main__":
    sys.exit(main())

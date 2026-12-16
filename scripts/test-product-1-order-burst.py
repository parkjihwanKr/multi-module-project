"""AWS CLI based 100-order PRODUCT burst and payment confirmation test.

Example (PowerShell; remove --execute for a read-only preflight):
  python scripts/test-product-1-order-burst.py prepare --profile dev \
    --buyer-sub <test-buyer-sub> --result product-1-orders.json --execute
  python scripts/test-product-1-order-burst.py confirm --profile dev \
    --buyer-sub <test-buyer-sub> --result product-1-orders.json \
    --payment-keys-file payment-keys.json --execute

The payment keys file is a JSON object mapping each prepared orderId to its own
valid TOSS paymentKey. Each key must be issued for that orderId and 100 KRW by
the provider's test checkout. This script never fabricates or stores those keys
in its results. It invokes Lambda directly with API Gateway v2 authorizer claims,
so it measures handler/queue processing, not API Gateway authentication or latency.
The buyer needs a valid profile shipping address and enough test inventory for
100 reservations. Default preflight checks six base tables and all their GSIs
for provisioned RCU=1/WCU=1, plus the supplied product row and sale period.
"""

import argparse
import concurrent.futures
import datetime as dt
import json
import pathlib
import subprocess
import sys
import tempfile
import time
import uuid


PRODUCT_ID = "20b5ac92-99cd-43ea-841d-367cf43900ee"
SELLER_SUB = "f458cd6c-0021-7006-019a-4444336ff19a"
PRICE = "100"
COUNT = 100
DEFAULT_TABLES = (
    "memeowhub-products-{env}", "memeowhub-orders-{env}",
    "memeowhub-order-prepare-queue-{env}", "memeowhub-inventories-{env}",
    "memeowhub-reservations-{env}", "memeowhub-payments-{env}",
)


def aws(args, *command):
    argv = ["aws", *command, "--region", args.region, "--no-cli-pager", "--output", "json"]
    if args.profile:
        argv += ["--profile", args.profile]
    result = subprocess.run(argv, text=True, capture_output=True, check=False)
    if result.returncode:
        raise RuntimeError(result.stderr.strip() or "AWS CLI failed: " + " ".join(command[:2]))
    return json.loads(result.stdout) if result.stdout.strip() else {}


def preflight(args):
    if args.env.lower() in ("prod", "production"):
        raise ValueError("Production environment is not allowed by this test script")
    if not args.buyer_sub or args.buyer_sub == SELLER_SUB:
        raise ValueError("--buyer-sub must be a real test buyer, different from the product seller")
    product_table = args.product_table or f"memeowhub-products-{args.env}"
    tables = args.capacity_table or [product_table, *
        (name.format(env=args.env) for name in DEFAULT_TABLES[1:])]
    if product_table not in tables:
        raise ValueError("--capacity-table must include the product table")
    capacities = {}
    for table in tables:
        description = aws(args, "dynamodb", "describe-table", "--table-name", table)["Table"]
        mode = description.get("BillingModeSummary", {}).get("BillingMode", "PROVISIONED")
        throughput = description.get("ProvisionedThroughput", {})
        units = (throughput.get("ReadCapacityUnits"), throughput.get("WriteCapacityUnits"))
        capacities[table] = {"mode": mode, "rcu": units[0], "wcu": units[1]}
        if mode != "PROVISIONED" or units != (1, 1):
            raise ValueError(f"{table} must have provisioned RCU=1 and WCU=1; found {capacities[table]}")
        for index in description.get("GlobalSecondaryIndexes", []):
            index_units = index.get("ProvisionedThroughput", {})
            index_capacity = (index_units.get("ReadCapacityUnits"),
                              index_units.get("WriteCapacityUnits"))
            if index_capacity != (1, 1):
                raise ValueError(f"{table}/{index['IndexName']} must have RCU=1 and WCU=1; "
                                 f"found {index_capacity}")
    item = aws(args, "dynamodb", "get-item", "--table-name", product_table,
               "--key", json.dumps({"id": {"S": PRODUCT_ID}}), "--consistent-read").get("Item")
    if not item:
        raise ValueError(f"Product {PRODUCT_ID} was not found in {product_table}")
    now_ms = int(time.time() * 1000)
    if (item.get("name", {}).get("S") != "상품#1"
            or item.get("categories", {}).get("S") != "GOODS"
            or item.get("status", {}).get("S") != "ON_SALE"
            or item.get("price", {}).get("N") != PRICE
            or not int(item.get("saleStartAt", {}).get("N", "0")) <= now_ms
                   < int(item.get("saleEndAt", {}).get("N", "0"))):
        raise ValueError("Product must be 상품#1/GOODS, ON_SALE, priced 100 KRW, and within its sale period")
    if item.get("userSub", {}).get("S") != SELLER_SUB:
        raise ValueError("Product seller does not match the supplied table row")
    return capacities


def event(sub, method, path, body=None, key=None, path_parameters=None):
    headers = {"content-type": "application/json"}
    if key:
        headers["Idempotency-Key"] = key
    return {
        "version": "2.0", "rawPath": path, "headers": headers,
        "requestContext": {"http": {"method": method, "path": path},
                           "authorizer": {"jwt": {"claims": {"sub": sub}}}},
        "pathParameters": path_parameters or {},
        "body": json.dumps(body, ensure_ascii=False) if body is not None else None,
        "isBase64Encoded": False,
    }


def invoke(args, function_name, payload):
    with tempfile.TemporaryDirectory(prefix="product-order-burst-") as folder:
        input_path = pathlib.Path(folder) / "event.json"
        output_path = pathlib.Path(folder) / "response.json"
        input_path.write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
        metadata = aws(args, "lambda", "invoke", "--function-name", function_name,
                       "--invocation-type", "RequestResponse", "--cli-binary-format",
                       "raw-in-base64-out", "--payload", f"fileb://{input_path}", str(output_path))
        raw = json.loads(output_path.read_text(encoding="utf-8"))
    if metadata.get("FunctionError"):
        return {"statusCode": 0, "error": raw.get("errorMessage", "Lambda FunctionError")}
    body = raw.get("body")
    try:
        data = json.loads(body) if isinstance(body, str) else body or {}
    except json.JSONDecodeError:
        data = {"unparsedBody": str(body)[:300]}
    status_code = raw.get("statusCode", 0)
    return {"statusCode": status_code, "data": data.get("data", {}),
            "error": (data.get("message") or data.get("error") or data.get("unparsedBody"))
                     if status_code >= 400 else None}


def invoke_safe(args, function_name, payload):
    try:
        return invoke(args, function_name, payload)
    except (RuntimeError, ValueError, OSError) as exc:
        return {"statusCode": 0, "error": str(exc)[:300]}


def prepare_one(args, sequence):
    request_id = str(uuid.uuid4())
    body = {"items": [{"targetId": PRODUCT_ID, "targetType": "PRODUCT",
                       "unitPrice": PRICE, "quantity": 1}],
            "useProfileShippingInfo": True}
    response = invoke_safe(args, args.prepare_function,
                           event(args.buyer_sub, "POST", "/v2/orders/prepare", body, request_id))
    return {"sequence": sequence, "requestId": request_id, "intake": response,
            "queueStatus": None, "orderId": None}


def poll_queue(args, records):
    pending = {row["requestId"]: row for row in records if row["intake"]["statusCode"] == 202}
    deadline = time.monotonic() + args.poll_seconds
    with concurrent.futures.ThreadPoolExecutor(max_workers=min(args.workers, 20)) as pool:
        while pending and time.monotonic() < deadline:
            batch = list(pending.values())
            responses = pool.map(lambda row: invoke_safe(args, args.queue_function,
                event(args.buyer_sub, "GET", f"/v2/orders/prepare/queue/{row['requestId']}",
                      path_parameters={"requestId": row["requestId"]})), batch)
            for row, response in zip(batch, responses):
                status = response.get("data", {}).get("status")
                if response["statusCode"] == 200 and status in ("SUCCEEDED", "FAILED"):
                    row["queueStatus"] = status
                    row["orderId"] = response["data"].get("orderId")
                    row["queueErrorCode"] = response["data"].get("errorCode")
                    pending.pop(row["requestId"], None)
            if pending:
                time.sleep(min(args.poll_interval, max(0, deadline - time.monotonic())))


def save(path, document):
    destination = pathlib.Path(path)
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_text(json.dumps(document, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def prepare(args):
    capacities = preflight(args)
    if not args.execute:
        print(json.dumps({"preflight": "passed", "count": COUNT, "productId": PRODUCT_ID,
                          "price": PRICE, "capacities": capacities}, ensure_ascii=False, indent=2))
        return 0
    started_at = dt.datetime.now(dt.timezone.utc).isoformat()
    with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as pool:
        records = list(pool.map(lambda sequence: prepare_one(args, sequence), range(1, COUNT + 1)))
    poll_queue(args, records)
    summary = {
        "requested": COUNT,
        "accepted": sum(row["intake"]["statusCode"] == 202 for row in records),
        "prepared": sum(row["queueStatus"] == "SUCCEEDED" and bool(row["orderId"]) for row in records),
        "failed": sum(row["queueStatus"] == "FAILED" for row in records),
        "unresolved": sum(row["intake"]["statusCode"] == 202 and not row["queueStatus"] for row in records),
    }
    summary["prepareSuccessRatePercent"] = round(100 * summary["prepared"] / COUNT, 2)
    document = {"productId": PRODUCT_ID, "buyerSub": args.buyer_sub, "startedAt": started_at,
                "endedAt": dt.datetime.now(dt.timezone.utc).isoformat(),
                "capacities": capacities, "summary": summary, "orders": records}
    save(args.result, document)
    print(json.dumps({"result": args.result, "summary": summary}, ensure_ascii=False, indent=2))
    return 0 if summary["prepared"] == COUNT else 1


def confirm_one(args, order_id, payment_key):
    response = invoke_safe(args, args.confirm_function,
                           event(args.buyer_sub, "POST", "/v2/payments/confirm",
                                 {"orderId": order_id, "providerCode": "TOSS",
                                  "paymentKey": payment_key, "currency": "KRW"}, str(uuid.uuid4())))
    data = response.get("data") or {}
    return {"orderId": order_id, "statusCode": response["statusCode"],
            "paymentId": data.get("paymentId"), "paymentStatus": data.get("paymentStatus"),
            "providerStatus": data.get("providerStatus"), "error": response.get("error")}


def poll_paid(args, results):
    pending = {row["orderId"]: row for row in results
               if row["statusCode"] == 200 and row["providerStatus"] == "DONE"}
    deadline = time.monotonic() + args.poll_seconds
    with concurrent.futures.ThreadPoolExecutor(max_workers=min(args.workers, 20)) as pool:
        while pending and time.monotonic() < deadline:
            batch = list(pending.values())
            responses = pool.map(lambda row: invoke_safe(args, args.get_order_function,
                event(args.buyer_sub, "GET", f"/v1/orders/{row['orderId']}",
                      path_parameters={"id": row["orderId"]})), batch)
            for row, response in zip(batch, responses):
                status = (response.get("data") or {}).get("orderStatus")
                if response["statusCode"] == 200:
                    row["finalOrderStatus"] = status
                    if status in ("PAID", "CANCELLED", "REFUNDED"):
                        pending.pop(row["orderId"], None)
            if pending:
                time.sleep(min(args.poll_interval, max(0, deadline - time.monotonic())))


def confirm(args):
    manifest = json.loads(pathlib.Path(args.result).read_text(encoding="utf-8"))
    if manifest.get("productId") != PRODUCT_ID or manifest.get("buyerSub") != args.buyer_sub:
        raise ValueError("Result manifest product or buyer does not match this test")
    orders = [row["orderId"] for row in manifest["orders"]
              if row.get("queueStatus") == "SUCCEEDED" and row.get("orderId")]
    keys = json.loads(pathlib.Path(args.payment_keys_file).read_text(encoding="utf-8"))
    if not isinstance(keys, dict) or any(not isinstance(keys.get(order), str) or not keys[order]
                                         for order in orders):
        raise ValueError("Payment keys file must map every prepared orderId to a nonempty paymentKey")
    if len(set(keys[order] for order in orders)) != len(orders):
        raise ValueError("Each order requires a distinct paymentKey")
    if not args.execute:
        print(json.dumps({"readyToConfirm": len(orders), "requested": COUNT,
                          "paymentKeyCount": len(keys)}, ensure_ascii=False, indent=2))
        return 0
    started_at = dt.datetime.now(dt.timezone.utc).isoformat()
    with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as pool:
        results = list(pool.map(lambda order: confirm_one(args, order, keys[order]), orders))
    poll_paid(args, results)
    confirmed = sum(row["statusCode"] == 200 and row["providerStatus"] == "DONE"
                    and bool(row["paymentId"]) for row in results)
    paid = sum(row.get("finalOrderStatus") == "PAID" for row in results)
    summary = {"requested": COUNT, "prepared": len(orders), "providerConfirmed": confirmed,
               "paidOrders": paid, "paymentConfirmationRatePercent": round(100 * confirmed / COUNT, 2),
               "endToEndSuccessRatePercent": round(100 * paid / COUNT, 2)}
    output = {"productId": PRODUCT_ID, "buyerSub": args.buyer_sub,
              "startedAt": started_at,
              "endedAt": dt.datetime.now(dt.timezone.utc).isoformat(),
              "summary": summary, "payments": results}
    save(args.payment_result, output)
    print(json.dumps({"result": args.payment_result, "summary": summary}, ensure_ascii=False, indent=2))
    return 0 if paid == COUNT else 1


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=("prepare", "confirm"))
    parser.add_argument("--env", default="dev")
    parser.add_argument("--region", default="ap-northeast-2")
    parser.add_argument("--profile")
    parser.add_argument("--buyer-sub", required=True)
    parser.add_argument("--workers", type=int, default=100)
    parser.add_argument("--poll-seconds", type=int, default=300)
    parser.add_argument("--poll-interval", type=int, default=5)
    parser.add_argument("--execute", action="store_true", help="Actually create orders or confirm payments")
    parser.add_argument("--capacity-table", action="append", help="Table to require RCU=1/WCU=1; repeatable")
    parser.add_argument("--product-table")
    parser.add_argument("--prepare-function")
    parser.add_argument("--queue-function")
    parser.add_argument("--confirm-function")
    parser.add_argument("--get-order-function")
    parser.add_argument("--result", default="product-1-order-burst.json")
    parser.add_argument("--payment-keys-file")
    parser.add_argument("--payment-result", default="product-1-payment-burst.json")
    args = parser.parse_args()
    if args.workers < 1 or args.poll_seconds < 1 or args.poll_interval < 1:
        parser.error("workers, poll-seconds, and poll-interval must be positive")
    args.prepare_function = args.prepare_function or f"prepare-order-line-adapters-{args.env}"
    args.queue_function = args.queue_function or f"get-queued-product-order-adapters-{args.env}"
    args.confirm_function = args.confirm_function or f"confirm-payment-adapters-v2-{args.env}"
    args.get_order_function = args.get_order_function or f"get-order-adapters-{args.env}"
    try:
        if args.command == "prepare":
            return prepare(args)
        if not args.payment_keys_file:
            parser.error("confirm requires --payment-keys-file")
        return confirm(args)
    except (RuntimeError, ValueError, OSError, KeyError, json.JSONDecodeError) as exc:
        parser.exit(2, f"error: {exc}\n")


if __name__ == "__main__":
    sys.exit(main())

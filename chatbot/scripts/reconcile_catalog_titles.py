"""Reconcile the existing catalog with the Bedrock data source's TITLE objects."""

import argparse
import hashlib
import json
import os
import re
import subprocess
import tempfile
import time
import unicodedata
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path


SOURCE_TYPES = ("PRODUCT", "EMOJI", "MEME_EMOJI", "EMOJI_ITEM")
LIST_FIELDS = {"tags": "tags", "colors": "color", "sizes": "size"}


def decode_cli_output(value):
    try:
        return value.decode("utf-8")
    except UnicodeDecodeError:
        return value.decode("cp949")


def aws(args, command, missing=None):
    base = ["aws", "--region", args.region, "--no-cli-pager", "--output", "json"]
    if args.profile:
        base.extend(["--profile", args.profile])
    result = subprocess.run(
        base + command, capture_output=True,
        env={**os.environ, "AWS_CLI_FILE_ENCODING": "UTF-8"},
    )
    if result.returncode:
        error = decode_cli_output(result.stderr)
        if missing and f"({missing})" in error:
            return None
        raise RuntimeError(error.strip())
    return json.loads(decode_cli_output(result.stdout)) if result.stdout.strip() else {}


def catalog_batches(args):
    for source in SOURCE_TYPES:
        cursor = None
        while True:
            command = [
                "dynamodb", "query", "--table-name", args.catalog_table,
                "--index-name", "SourceTypeUpdatedAtIndex",
                "--key-condition-expression", "#source = :source",
                "--expression-attribute-names", json.dumps({"#source": "sourceType", "#id": "id"}),
                "--expression-attribute-values", json.dumps({":source": {"S": source}}),
                "--projection-expression", "#id", "--limit", "100", "--no-paginate",
            ]
            if cursor:
                command.extend(["--exclusive-start-key", json.dumps(cursor)])
            page = aws(args, command)
            keys = [{"id": item["id"]} for item in page.get("Items", [])]
            if keys:
                yield keys
            cursor = page.get("LastEvaluatedKey")
            if not cursor:
                break


def current_items(args, keys):
    fields = ("id", "name", "sourceType", "sourceId", "status", "searchable", "price",
              "category", "tags", "color", "size")
    names = {"#" + field: field for field in fields}
    requests = {args.catalog_table: {
        "Keys": keys,
        "ConsistentRead": True,
        "ProjectionExpression": ", ".join(names),
        "ExpressionAttributeNames": names,
    }}
    for attempt in range(6):
        result = aws(args, ["dynamodb", "batch-get-item", "--request-items", json.dumps(requests)])
        yield from result.get("Responses", {}).get(args.catalog_table, [])
        requests = result.get("UnprocessedKeys", {})
        if not requests:
            return
        time.sleep(0.1 * 2**attempt)
    raise RuntimeError("DynamoDB did not return all catalog items.")


def text(item, field):
    return item.get(field, {}).get("S", "")


def strings(attribute):
    if "SS" in attribute:
        return sorted(attribute["SS"])
    if "L" in attribute:
        return sorted(value["S"] for value in attribute["L"] if "S" in value)
    return [attribute["S"]] if "S" in attribute else []


def plain_title(value):
    # Apply the same TITLE document cleanup as ChatbotCatalogDocumentBuilder.
    value = unicodedata.normalize("NFKC", value)
    for entity, character in (("&lt;", "<"), ("&gt;", ">"), ("&nbsp;", " "), ("&amp;", "&")):
        value = value.replace(entity, character)
    value = re.sub(r"<(script|style)\b[^>]*>.*?</\1\s*>", " ", value, flags=re.I | re.S)
    value = re.sub(r"<[^>]+>", " ", value)
    value = "".join(" " if unicodedata.category(char) == "Cc" else char for char in value)
    return "상품명: " + " ".join(value.split())[:1000]


def title_document(item):
    status, source, name = (text(item, field) for field in ("status", "sourceType", "name"))
    if (status not in ("ON_SALE", "COMING_SOON") or source not in SOURCE_TYPES
            or not item.get("searchable", {}).get("BOOL", False)
            or not text(item, "sourceId").strip() or not name.strip()
            or "N" not in item.get("price", {})):
        return None
    catalog_id = text(item, "id")
    metadata = {
        "catalogId": catalog_id, "sourceType": source, "category": text(item, "category"),
        "status": status, "documentType": "TITLE",
    }
    for field, attribute in LIST_FIELDS.items():
        values = strings(item.get(attribute, {}))
        if values:
            metadata[field] = values
    if len(json.dumps(metadata, ensure_ascii=False, separators=(",", ":")).encode("utf-8")) > 1024:
        raise ValueError(f"TITLE metadata exceeds the size limit for {catalog_id}.")
    key = "commerce-catalog/" + hashlib.sha256(catalog_id.encode("utf-8")).hexdigest() + ".txt"
    return key, plain_title(name), {"metadataAttributes": metadata}


def read_object(args, key, path):
    info = aws(args, ["s3api", "get-object", "--bucket", args.bucket, "--key", key, str(path)],
               missing="NoSuchKey")
    if info is None:
        return None, None
    return info["ETag"], path.read_bytes()


def write_object(args, key, path, content, content_type, etag):
    path.write_bytes(content)
    condition = ["--if-match", etag] if etag else ["--if-none-match", "*"]
    aws(args, ["s3api", "put-object", "--bucket", args.bucket, "--key", key, "--body", str(path),
               "--content-type", content_type] + condition)


def same_metadata(existing, expected):
    if existing is None:
        return False
    try:
        current = json.loads(existing)
    except (ValueError, UnicodeError):
        return False
    if isinstance(current, dict) and isinstance(current.get("metadataAttributes"), dict):
        attributes = current["metadataAttributes"]
        for field in LIST_FIELDS:
            values = attributes.get(field)
            if isinstance(values, list) and all(isinstance(value, str) for value in values):
                attributes[field] = sorted(values)
    return current == expected


def reconcile(args, item):
    document = title_document(item)
    if document is None:
        return "skipped"
    key, title, metadata = document
    metadata_key = key + ".metadata.json"
    with tempfile.TemporaryDirectory() as directory:
        path = Path(directory) / "object"
        title_etag, previous_title = read_object(args, key, path)
        metadata_etag, previous_metadata = read_object(args, metadata_key, path)
        title_bytes = title.encode("utf-8")
        title_changed = previous_title != title_bytes
        metadata_changed = not same_metadata(previous_metadata, metadata)
        if metadata_changed:
            write_object(args, metadata_key, path, json.dumps(metadata, ensure_ascii=False).encode("utf-8"),
                         "application/json", metadata_etag)
        if title_changed:
            write_object(args, key, path, title_bytes, "text/plain; charset=utf-8", title_etag)
        if previous_title is None:
            return "created"
        return "updated" if title_changed or metadata_changed else "unchanged"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--catalog-table", required=True)
    parser.add_argument("--bucket", required=True)
    parser.add_argument("--region", required=True)
    parser.add_argument("--profile")
    args = parser.parse_args()
    counts = Counter()
    with ThreadPoolExecutor(max_workers=6) as executor:
        for keys in catalog_batches(args):
            counts.update(executor.map(lambda item: reconcile(args, item), current_items(args, keys)))
    print("Catalog TITLE: " + ", ".join(
        f"{status}={counts[status]}" for status in ("created", "updated", "unchanged", "skipped")))


if __name__ == "__main__":
    main()

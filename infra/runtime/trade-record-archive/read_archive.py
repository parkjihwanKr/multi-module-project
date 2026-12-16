import argparse
import hashlib
from pathlib import Path

import boto3

from worker import MAX_ARCHIVE_BYTES, attr, id_key, archive_catalog_id


def main():
    parser = argparse.ArgumentParser(description="Retrieve a protected trade archive by its original table and ID.")
    parser.add_argument("--source-table", required=True)
    parser.add_argument("--id", required=True)
    parser.add_argument("--catalog", required=True)
    parser.add_argument("--bucket", required=True)
    parser.add_argument("--profile")
    parser.add_argument("--region", default="ap-northeast-2")
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()

    session = boto3.Session(profile_name=args.profile, region_name=args.region)
    db = session.client("dynamodb")
    record = db.get_item(TableName=args.catalog, Key=id_key(archive_catalog_id(args.source_table, args.id)),
                         ConsistentRead=True).get("Item", {})
    key = attr(record, "archiveKey")
    if not key or not key.startswith("trade-records/v1/"):
        parser.error("No archive is registered for that table and ID.")
    size = int(attr(record, "archiveBytes", "N") or "0")
    if not 0 < size <= MAX_ARCHIVE_BYTES:
        parser.error("Invalid archive size in the catalog.")
    body = session.client("s3").get_object(Bucket=args.bucket, Key=key)["Body"]
    try:
        data = body.read(size + 1)
    finally:
        body.close()
    if len(data) != size or hashlib.sha256(data).hexdigest() != attr(record, "sha256"):
        parser.error("Archive integrity check failed.")
    with args.output.open("xb") as output:
        output.write(data)
    print("Archive integrity verified and file saved.")


if __name__ == "__main__":
    main()

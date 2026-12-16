"""Queue existing catalog IDs and upload the versioned customer-support documents."""
import argparse
import hashlib
import json
import os
import pathlib
import subprocess
import uuid


def decode(value):
    try:
        return value.decode("utf-8")
    except UnicodeDecodeError:
        return value.decode("cp949")


def aws(args, command):
    base = ["aws", "--region", args.region, "--no-cli-pager", "--output", "json"]
    if args.profile:
        base += ["--profile", args.profile]
    result = subprocess.run(base + command, capture_output=True,
                            env={**os.environ, "AWS_CLI_FILE_ENCODING": "UTF-8"})
    if result.returncode:
        raise RuntimeError(decode(result.stderr).strip())
    text = decode(result.stdout)
    return json.loads(text) if text.strip() else {}


def bootstrap(args):
    stack = aws(args, ["cloudformation", "describe-stacks", "--stack-name", args.stack])
    outputs = {item["OutputKey"]: item["OutputValue"] for item in stack["Stacks"][0]["Outputs"]}
    queued = 0
    for source_type in ("PRODUCT", "EMOJI", "MEME_EMOJI", "EMOJI_ITEM"):
        cursor = None
        while True:
            command = ["dynamodb", "query", "--table-name", args.catalog_table,
                       "--index-name", "SourceTypeUpdatedAtIndex", "--key-condition-expression", "#type = :type",
                       "--expression-attribute-names", json.dumps({"#type": "sourceType", "#id": "id"}),
                       "--expression-attribute-values", json.dumps({":type": {"S": source_type}}),
                       "--projection-expression", "#id", "--no-paginate"]
            if cursor:
                command += ["--exclusive-start-key", json.dumps(cursor)]
            page = aws(args, command)
            for item in page.get("Items", []):
                catalog_id = item["id"]["S"]
                group = "commerce-catalog-" + hashlib.sha256(catalog_id.encode("utf-8")).hexdigest() + ".txt"
                aws(args, ["sqs", "send-message", "--queue-url", outputs["IndexQueueUrl"],
                           "--message-body", catalog_id, "--message-group-id", group,
                           "--message-deduplication-id", str(uuid.uuid4())])
                queued += 1
            cursor = page.get("LastEvaluatedKey")
            if not cursor:
                break
    if not args.catalog_only:
        guides = pathlib.Path(__file__).resolve().parents[1] / "knowledge" / "guides"
        for source in sorted(guides.iterdir()):
            if source.is_file():
                aws(args, ["s3", "cp", str(source), f"s3://{outputs['DocumentBucket']}/guides/{source.name}", "--only-show-errors"])
        print("Uploaded guide documents.")
    print(f"Queued {queued} catalog IDs for TITLE and RECOMMENDATION indexing.")
    print("Wait for the queue to drain, then start KB ingestion and confirm COMPLETE before API verification.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--stack", required=True)
    parser.add_argument("--catalog-table", required=True)
    parser.add_argument("--region", default="ap-northeast-2")
    parser.add_argument("--profile")
    parser.add_argument("--catalog-only", action="store_true", help="Queue catalog documents without uploading guide files.")
    bootstrap(parser.parse_args())

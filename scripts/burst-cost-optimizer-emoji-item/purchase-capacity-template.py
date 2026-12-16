"""Build a CloudFormation template update limited to shared table and purchase throughput."""

import argparse
from pathlib import Path

import yaml
from yaml.nodes import MappingNode, ScalarNode, SequenceNode


PAYMENT_TABLES = ("PaymentsTable", "PaymentsOutboxTable", "PaymentRetryTable")
TABLES = {
    "payment": PAYMENT_TABLES,
    "entitlement": ("EmojiItemEntitlementTable",),
    "order": ("OrdersTable", "OrderOutboxTable"),
    "session": ("SessionTable",),
    "catalog": ("CommerceCatalogTable",),
}


def field(node, name):
    if not isinstance(node, MappingNode):
        raise ValueError(f"Expected a mapping containing {name}")
    for key, value in node.value:
        if key.value == name:
            return value
    raise ValueError(f"Missing field: {name}")


def remove_field(node, name):
    node.value = [(key, value) for key, value in node.value if key.value != name]


def replace_field(node, name, value):
    remove_field(node, name)
    node.value.append((ScalarNode("tag:yaml.org,2002:str", name), value))


def resource_properties(root, name, expected_type):
    resource = field(field(root, "Resources"), name)
    if field(resource, "Type").value != expected_type:
        raise ValueError(f"Unexpected resource type: {name}")
    return field(resource, "Properties")


def on_demand(root, name):
    props = resource_properties(root, name, "AWS::DynamoDB::Table")
    replace_field(props, "BillingMode", ScalarNode("tag:yaml.org,2002:str", "PAY_PER_REQUEST"))
    remove_field(props, "ProvisionedThroughput")
    indexes = [value for key, value in props.value if key.value == "GlobalSecondaryIndexes"]
    if indexes:
        if not isinstance(indexes[0], SequenceNode):
            raise ValueError(f"Unrecognized global secondary indexes: {name}")
        for index in indexes[0].value:
            remove_field(index, "ProvisionedThroughput")


def raise_mapping_setting(root, mapping, setting, target, nested=None):
    props = resource_properties(root, mapping, "AWS::Lambda::EventSourceMapping")
    if nested:
        props = field(props, nested)
    replace_field(props, setting, ScalarNode("tag:yaml.org,2002:int", str(target)))


def prepare(source, domain, stream_batch, consumers, tables=None):
    root = yaml.compose(source, Loader=yaml.SafeLoader)
    for name in tables or TABLES[domain]:
        on_demand(root, name)
    if domain == "payment":
        if stream_batch is not None:
            raise_mapping_setting(root, "PaymentOutboxStreamEventSourceMapping", "BatchSize", stream_batch)
        if consumers is not None:
            raise_mapping_setting(root, "PaymentOutboxConsumerEventSourceMapping", "MaximumConcurrency",
                                  consumers, nested="ScalingConfig")
    return yaml.serialize(root)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("domain", choices=TABLES)
    parser.add_argument("source", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--stream-batch", type=int)
    parser.add_argument("--consumers", type=int)
    parser.add_argument("--table", action="append")
    args = parser.parse_args()
    output = prepare(args.source.read_text(encoding="utf-8-sig"), args.domain,
                     args.stream_batch, args.consumers, args.table)
    args.output.write_text(output, encoding="utf-8")

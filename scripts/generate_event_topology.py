#!/usr/bin/env python3
from __future__ import annotations

import re
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CATALOG = ROOT / "docs/contracts/events/event-catalog.yaml"
TOPOLOGY_YAML = ROOT / "docs/architecture/event-topology.yaml"
KAFKA_TOPICS = ROOT / "common/common-application/src/main/java/com/zero/common/application/kafka/KafkaTopics.java"
OUTPUT = ROOT / "docs/architecture/kafka-topology.puml"


def load_catalog() -> list[dict[str, object]]:
    entries: list[dict[str, object]] = []
    current: dict[str, object] | None = None

    for raw_line in CATALOG.read_text(encoding="utf-8").splitlines():
        line = raw_line.rstrip()
        event_match = re.match(r"^\s*-\s+eventName:\s*(.+)\s*$", line)
        if event_match:
            if current:
                entries.append(current)
            current = {"eventName": event_match.group(1).strip()}
            continue

        if current is None:
            continue

        scalar_match = re.match(r"^\s+([A-Za-z][A-Za-z0-9_]*)\s*:\s*(.+?)\s*$", line)
        if scalar_match:
            key = scalar_match.group(1)
            value = scalar_match.group(2).strip()
            if value.startswith("[") and value.endswith("]"):
                items = [item.strip() for item in value[1:-1].split(",") if item.strip()]
                current[key] = items
            else:
                current[key] = value

    if current:
        entries.append(current)
    return entries


def load_topic_constants() -> dict[str, str]:
    constants: dict[str, str] = {}
    for line in KAFKA_TOPICS.read_text(encoding="utf-8").splitlines():
        match = re.search(r'public static final String\s+([A-Z0-9_]+)\s*=\s*"([^"]+)";', line)
        if match:
            constants[match.group(1)] = match.group(2)
    return constants


def scan_code_consumers(topic_constants: dict[str, str]) -> dict[str, set[str]]:
    consumers: dict[str, set[str]] = defaultdict(set)
    listener_re = re.compile(r"@KafkaListener\(topics\s*=\s*KafkaTopics\.([A-Z0-9_]+)")

    for path in ROOT.rglob("*.java"):
        if "target/" in path.as_posix():
            continue
        if "/src/test/" in path.as_posix():
            continue

        text = path.read_text(encoding="utf-8", errors="ignore")
        matches = listener_re.findall(text)
        if not matches:
            continue

        service = service_name_for_path(path)
        for constant in matches:
            topic = topic_constants.get(constant)
            if topic:
                consumers[topic].add(service)

    return consumers


def service_name_for_path(path: Path) -> str:
    rel = path.relative_to(ROOT)
    return rel.parts[0]


def load_descriptive_topology() -> dict[str, dict[str, object]]:
    topology: dict[str, dict[str, object]] = {}
    if not TOPOLOGY_YAML.exists():
        return topology

    current_name: str | None = None
    current: dict[str, object] | None = None
    in_consumers = False

    for raw_line in TOPOLOGY_YAML.read_text(encoding="utf-8").splitlines():
        line = raw_line.rstrip()
        event_match = re.match(r"^\s{2}([a-z0-9.-]+):\s*$", line)
        if event_match:
            if current_name and current:
                topology[current_name] = current
            current_name = event_match.group(1)
            current = {}
            in_consumers = False
            continue

        if current is None:
            continue

        if re.match(r"^\s{4}consumers:\s*$", line):
            current["consumers"] = []
            in_consumers = True
            continue

        if in_consumers:
            consumer_match = re.match(r"^\s{6}-\s+(.+)\s*$", line)
            if consumer_match:
                current.setdefault("consumers", []).append(consumer_match.group(1).strip())
                continue
            in_consumers = False

        scalar_match = re.match(r"^\s{4}([a-zA-Z0-9_]+):\s*(.+)\s*$", line)
        if scalar_match:
            current[scalar_match.group(1)] = scalar_match.group(2).strip()

    if current_name and current:
        topology[current_name] = current
    return topology


def normalize_consumers(value: object) -> list[str]:
    if isinstance(value, list):
        return [str(item) for item in value]
    if value in (None, ""):
        return []
    return [str(value)]


def render(entries: list[dict[str, object]], code_consumers: dict[str, set[str]], descriptive: dict[str, dict[str, object]]) -> str:
    service_nodes = set()
    topic_nodes = set()
    lines: list[str] = [
        "@startuml",
        "left to right direction",
        "skinparam componentStyle rectangle",
        "skinparam wrapWidth 240",
        "skinparam maxMessageSize 240",
        'legend top',
        '|= Source |= Meaning |',
        '| event-catalog | canonical producer/consumer mapping |',
        '| code scan | @KafkaListener consumer discovered from implementation |',
        '| event-topology.yaml | descriptive fallback only |',
        'endlegend',
        "",
    ]

    for entry in entries:
        topic = str(entry.get("topic", "")).strip()
        producer = str(entry.get("producer", "")).strip()
        event_name = str(entry.get("eventName", "")).strip()
        consumers = set(normalize_consumers(entry.get("consumers")))
        consumers.update(code_consumers.get(topic, set()))

        if event_name in descriptive:
            extra = descriptive[event_name]
            if not producer:
                producer = str(extra.get("producer", "")).strip()
            if not topic:
                topic = str(extra.get("topic", "")).strip()
            consumers.update(normalize_consumers(extra.get("consumers")))

        if not topic or not producer:
            continue

        service_nodes.add(producer)
        topic_nodes.add(topic)
        for consumer in consumers:
            if consumer:
                service_nodes.add(consumer)

    for service in sorted(service_nodes):
        alias = service.upper().replace("-", "_")
        lines.append(f'component "{service}" as {alias}')

    for topic in sorted(topic_nodes):
        alias = topic.upper().replace(".", "_").replace("-", "_")
        lines.append(f'queue "{topic}" as {alias}')

    lines.append("")

    rendered = set()
    for entry in entries:
        topic = str(entry.get("topic", "")).strip()
        producer = str(entry.get("producer", "")).strip()
        event_name = str(entry.get("eventName", "")).strip()
        consumers = set(normalize_consumers(entry.get("consumers")))
        consumers.update(code_consumers.get(topic, set()))

        if event_name in descriptive:
            consumers.update(normalize_consumers(descriptive[event_name].get("consumers")))

        if not topic or not producer:
            continue

        producer_alias = producer.upper().replace("-", "_")
        topic_alias = topic.upper().replace(".", "_").replace("-", "_")
        edge = (producer_alias, topic_alias, event_name)
        if edge not in rendered:
            lines.append(f"{producer_alias} --> {topic_alias} : {event_name}")
            rendered.add(edge)

        for consumer in sorted(c for c in consumers if c):
            consumer_alias = consumer.upper().replace("-", "_")
            edge = (topic_alias, consumer_alias, event_name)
            if edge not in rendered:
                lines.append(f"{topic_alias} --> {consumer_alias} : {event_name}")
                rendered.add(edge)

    lines.append("@enduml")
    return "\n".join(lines) + "\n"


def main() -> None:
    entries = load_catalog()
    constants = load_topic_constants()
    code_consumers = scan_code_consumers(constants)
    descriptive = load_descriptive_topology()
    OUTPUT.write_text(render(entries, code_consumers, descriptive), encoding="utf-8")
    print(OUTPUT.relative_to(ROOT))


if __name__ == "__main__":
    main()

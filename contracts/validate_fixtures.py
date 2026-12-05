"""Kiểm mọi fixture trong fixture-map.json theo schema của openapi.yaml.

Chạy: python contracts/validate_fixtures.py   (cần PyYAML: pip install pyyaml)
Hỗ trợ phần OpenAPI 3.0 mà hợp đồng dùng: $ref, allOf, type, nullable, enum, required,
properties, additionalProperties: false, items, minimum/maximum, maxItems, minLength,
pattern, format (uuid, date, date-time UTC không mili-giây, email, uri).
"""
from pathlib import Path
import json
import re
import sys

import yaml

root = Path(__file__).resolve().parent
spec = yaml.safe_load((root / "openapi.yaml").read_text(encoding="utf-8"))
schemas = spec["components"]["schemas"]
fixture_map = json.loads((root / "fixture-map.json").read_text(encoding="utf-8"))

FORMATS = {
    "uuid": re.compile(r"^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$"),
    "date": re.compile(r"^\d{4}-\d{2}-\d{2}$"),
    "date-time": re.compile(r"^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z$"),
    "email": re.compile(r"^[^@\s]+@[^@\s]+$"),
    "uri": re.compile(r"^https?://\S+$"),
}
TYPES = {
    "object": lambda v: isinstance(v, dict),
    "array": lambda v: isinstance(v, list),
    "string": lambda v: isinstance(v, str),
    "integer": lambda v: isinstance(v, int) and not isinstance(v, bool),
    "number": lambda v: isinstance(v, (int, float)) and not isinstance(v, bool),
    "boolean": lambda v: isinstance(v, bool),
}


def check(value, schema, where, problems):
    if "$ref" in schema:
        return check(value, schemas[schema["$ref"].rsplit("/", 1)[1]], where, problems)
    if value is None:
        if not schema.get("nullable"):
            problems.append(f"{where}: null không được phép")
        return
    for part in schema.get("allOf", []):
        check(value, part, where, problems)
    kind = schema.get("type")
    if kind and not TYPES[kind](value):
        problems.append(f"{where}: cần {kind}, nhận {type(value).__name__}")
        return
    if "enum" in schema and value not in schema["enum"]:
        problems.append(f"{where}: {value!r} ngoài enum")
    if "minimum" in schema and value < schema["minimum"]:
        problems.append(f"{where}: {value} < {schema['minimum']}")
    if "maximum" in schema and value > schema["maximum"]:
        problems.append(f"{where}: {value} > {schema['maximum']}")
    if isinstance(value, str):
        fmt = schema.get("format")
        if fmt in FORMATS and not FORMATS[fmt].match(value):
            problems.append(f"{where}: {value!r} sai định dạng {fmt}")
        if "pattern" in schema and not re.search(schema["pattern"], value):
            problems.append(f"{where}: {value!r} không khớp {schema['pattern']}")
        if len(value) < schema.get("minLength", 0):
            problems.append(f"{where}: chuỗi quá ngắn")
    if isinstance(value, list):
        if len(value) > schema.get("maxItems", len(value)):
            problems.append(f"{where}: quá {schema['maxItems']} phần tử")
        for i, item in enumerate(value):
            check(item, schema.get("items", {}), f"{where}[{i}]", problems)
    if isinstance(value, dict):
        props = schema.get("properties", {})
        for key in schema.get("required", []):
            if key not in value:
                problems.append(f"{where}: thiếu {key}")
        for key, item in value.items():
            if key in props:
                check(item, props[key], f"{where}.{key}", problems)
            elif schema.get("additionalProperties") is False:
                problems.append(f"{where}: trường lạ {key}")


problems = []
listed = set(fixture_map)
on_disk = {p.name for p in (root / "fixtures").glob("*.json")}
for name in sorted(on_disk - listed):
    problems.append(f"{name}: có file nhưng thiếu trong fixture-map.json")
for name, entry in fixture_map.items():
    target = root / "fixtures" / name
    if not target.is_file():
        problems.append(f"{name}: thiếu file")
        continue
    check(json.loads(target.read_text(encoding="utf-8")), {"$ref": "#/components/schemas/" + entry["schema"]},
          name, problems)
    if entry["schema"] == "ErrorResponse":
        code = json.loads(target.read_text(encoding="utf-8"))["error"]["code"]
        status = name.split("-")[1]
        if name != f"error-{status}-{code.lower()}.json":
            problems.append(f"{name}: tên file không khớp mã {code}")
if problems:
    sys.exit("\n".join(problems))
print(f"Fixtures {spec['info']['version']}: {len(fixture_map)} file khớp schema")

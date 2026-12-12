#!/usr/bin/env python3
import sys
import xml.etree.ElementTree as ET


def main() -> int:
    if len(sys.argv) != 2:
        print("Usage: read_pom_version.py <pom.xml path>", file=sys.stderr)
        return 2

    path = sys.argv[1]
    root = ET.parse(path).getroot()
    namespace = root.tag.split("}")[0].strip("{")
    version_element = root.find(f"{{{namespace}}}version")

    if version_element is None or not version_element.text or not version_element.text.strip():
        print("Unable to read project version from pom.xml", file=sys.stderr)
        return 1

    print(version_element.text.strip())
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

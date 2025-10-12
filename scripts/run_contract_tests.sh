#!/usr/bin/env bash
set -euo pipefail

# Contract test stub - executes schema validation tests under tests module.
mvn -pl tests -am test

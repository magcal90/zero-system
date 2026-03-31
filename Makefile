# Makefile

PLANTUML=plantuml
DIAGRAMS_DIR=docs/diagrams
DOCKER_COMPOSE?=docker compose

PUML_FILES=$(wildcard $(DIAGRAMS_DIR)/*.puml)
PNG_FILES=$(PUML_FILES:.puml=.png)
SVG_FILES=$(PUML_FILES:.puml=.svg)

all: png svg

png: $(PNG_FILES)
svg: $(SVG_FILES)

%.png: %.puml
	$(PLANTUML) -tpng $<

%.svg: %.puml
	$(PLANTUML) -tsvg $<

clean:
	rm -f $(PNG_FILES) $(SVG_FILES)

shields:
	@echo "# Shields Preview\n" > docs/SHIELDS-PREVIEW.md
	@grep -oE '!\[[^]]*\]\([^)]*\)' docs/SHIELDS.md >> docs/SHIELDS-PREVIEW.md

.PHONY: docker-build docker-up docker-down docker-logs

docker-build:
	$(DOCKER_COMPOSE) build

docker-up:
	$(DOCKER_COMPOSE) up -d

docker-down:
	$(DOCKER_COMPOSE) down

docker-logs:
	$(DOCKER_COMPOSE) logs -f

.PHONY: openapi openapi-lint event-contract-compat

openapi:
	python3 scripts/generate_openapi.py

openapi-lint:
	python3 -c "import yaml" >/dev/null 2>&1 || python3 -m pip install --user pyyaml
	python3 scripts/lint_openapi.py

event-contract-compat:
	python3 scripts/check_event_contract_compatibility.py

.PHONY: architecture-enforcement architecture-preflight architecture-ci-parity arch-ignored-java-check

architecture-enforcement:
	./scripts/run_architecture_enforcement_gate.sh

architecture-preflight:
	./scripts/run_architecture_preflight.sh

architecture-ci-parity:
	./scripts/run_architecture_preflight.sh
	./scripts/run_architecture_enforcement_gate.sh

arch-ignored-java-check:
	./scripts/check_ignored_java_sources.sh

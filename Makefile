# Makefile

PLANTUML=plantuml
DIAGRAMS_DIR=docs/diagrams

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

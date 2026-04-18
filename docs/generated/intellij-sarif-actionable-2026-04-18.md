# IntelliJ SARIF Actionable Triage (2026-04-18)

Source: `report_2026-04-18_11-31-02.sarif.json`
Filtered data: `docs/generated/intellij-sarif-actionable-2026-04-18.json`

Actionable findings selected: **2**

## Counts By Rule

| Rule | Count |
|---|---:|
| VulnerableLibrariesLocal | 1 |
| ShellCheck | 1 |

## Counts By Top-Level Module

| Module | Count |
|---|---:|
| wagering-service | 1 |
| scripts | 1 |

## Top 40 Files

| File | Count |
|---|---:|
| wagering-service/wagering-domain/wagering-domain-core/pom.xml | 1 |
| scripts/dlq_replay.sh | 1 |

## First 120 Findings (Sample)

| Rule | File | Line | Message |
|---|---|---:|---|
| VulnerableLibrariesLocal | wagering-service/wagering-domain/wagering-domain-core/pom.xml | 21 | <html><body> Dependency maven:org.apache.commons:commons-lang3:3.17.0 is vulnerable <ul><li><a href="https://www.mend.io/vulnerability-database/CVE-2025-48924?utm_source=Jetbrains">CVE-2025-48924</a> 5.3 Insufficient Information </li></ul> Results powered by <a href="https://www.mend.io/jetbrains-lp/?utm_source=JetBrains">Mend.io</a></body> </html> |
| ShellCheck | scripts/dlq_replay.sh | 280 | attempt appears unused. Verify use (or export if used externally). |

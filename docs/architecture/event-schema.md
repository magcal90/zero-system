# event-schema.md
# Defines event payloads, focusing on race result masks

ResultMasks:
  type: object
  description: >
    Official finishing order of a race represented as 4×64-bit hex masks.
    Each field may contain multiple bits (for dead-heats).
  properties:
    first:
      type: string
      pattern: "^0x[0-9A-Fa-f]+$"
      description: Mask of starters finishing first.
    second:
      type: string
      pattern: "^0x[0-9A-Fa-f]+$"
      description: Mask of starters finishing second.
    third:
      type: string
      pattern: "^0x[0-9A-Fa-f]+$"
      description: Mask of starters finishing third.
    fourth:
      type: string
      pattern: "^0x[0-9A-Fa-f]+$"
      description: Mask of starters finishing fourth.
  required:
    - first

---

**Example JSON payload:**

```json
{
  "raceId": "R123",
  "results": {
    "first":  "0x1",
    "second": "0x18",
    "third":  "0x20",
    "fourth": "0x40"
  }
}
```

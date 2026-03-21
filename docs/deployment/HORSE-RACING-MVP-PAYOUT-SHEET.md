# Horse Racing MVP Payout Verification Sheet

## Purpose
This sheet is the worked dividend and payout reference for the bounded showcase products:

- `WIN`
- `PLA`
- `FCT`
- `PFT`
- `TCE`
- `TRO`
- `QTT`

Rounding basis:

- declared dividends round down to the nearest whole dollar
- minimum dividend floor (when enabled) applies after rounding-down; default runtime floor is `1.00`
- payout = declared dividend x winning units on the ticket
- breakage = net pool - (declared dividend x winning units in the pool)

Canonical worked result:

- `1st=4`
- `2nd=7`
- `3rd=2`
- `4th=9`

## Summary Table

| Product | Winning Selection | Sample Winning Units | Net Pool | Winning Units In Pool | Raw Dividend | Declared Dividend | Sample Payout | Breakage |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `WIN` | `4` | `2` | `1200` | `83` | `14.4578` | `14` | `28` | `38` |
| `PLA` | `2` | `3` | `600` place share | `72` | `8.3333` | `8` | `24` | `24` |
| `FCT` | `4-7` | `2` | `1500` | `41` | `36.5853` | `36` | `72` | `24` |
| `PFT` | `4-2` | `1` | `700` pair share | `44` | `15.9090` | `15` | `15` | `40` |
| `TCE` | `4-7-2` | `1` | `900` | `17` | `52.9411` | `52` | `52` | `16` |
| `TRO` | `2-4-7` | `2` | `1300` | `29` | `44.8275` | `44` | `88` | `24` |
| `QTT` | `4-7-2-9` | `1` | `1600` | `11` | `145.4545` | `145` | `145` | `5` |

## Product Breakdown

### WIN
- net pool = `1200`
- winning units in pool = `83`
- raw dividend = `1200 / 83 = 14.4578...`
- declared dividend = `14`
- sample winning ticket units = `2`
- sample payout = `14 x 2 = 28`
- breakage = `1200 - (14 x 83) = 38`

### PLA
Place share assumes an 8-runner race with three place dividend partitions.

For the showcased winning ticket on horse `2`:
- place share = `600`
- winning units = `72`
- raw dividend = `600 / 72 = 8.3333...`
- declared dividend = `8`
- sample winning ticket units = `3`
- sample payout = `8 x 3 = 24`
- breakage on this place share = `600 - (8 x 72) = 24`

### FCT
- winning pair = `4-7`
- net pool = `1500`
- winning units = `41`
- raw dividend = `1500 / 41 = 36.5853...`
- declared dividend = `36`
- sample winning ticket units = `2`
- sample payout = `36 x 2 = 72`
- breakage = `1500 - (36 x 41) = 24`

### PFT
Showcased winning pair = `4-2`.

- pair share = `700`
- winning units = `44`
- raw dividend = `700 / 44 = 15.9090...`
- declared dividend = `15`
- sample winning ticket units = `1`
- sample payout = `15`
- breakage = `700 - (15 x 44) = 40`

### TCE
- winning order = `4-7-2`
- net pool = `900`
- winning units = `17`
- raw dividend = `900 / 17 = 52.9411...`
- declared dividend = `52`
- sample payout = `52`
- breakage = `16`

### TRO
- winning trio set = `{4,7,2}`
- net pool = `1300`
- winning units = `29`
- raw dividend = `1300 / 29 = 44.8275...`
- declared dividend = `44`
- sample winning ticket units = `2`
- sample payout = `88`
- breakage = `24`

### QTT
- winning order = `4-7-2-9`
- net pool = `1600`
- winning units = `11`
- raw dividend = `1600 / 11 = 145.4545...`
- declared dividend = `145`
- sample payout = `145`
- breakage = `5`

## Demo Use
During the demo, compare:

- the declared dividend emitted on `zero.dividend.evt.v1`
- the settlement amount queried from `settlement-service`
- the resulting wallet credit

The runtime pool totals will vary from this worked sheet unless you seed the exact same stake distribution. Treat this sheet as the operator verification reference for the formulas and rounding behavior, not as a hardcoded expectation for every ad hoc demo run.

Minimum dividend check example (for verification):

- net pool `83`, winning units `120` -> raw `0.6916...`
- rounded-down dividend would be `0`
- with minimum floor enabled at `1.00`, declared dividend becomes `1`
- sample ticket with `3` winning units pays `3`

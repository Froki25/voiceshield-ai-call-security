# Semester 1 Python prototype review

The supplied prototype proves that the local components can be connected, but it is intentionally preserved as a baseline instead of being treated as production logic.

| Area | Current behavior | Semester 2 change |
|---|---|---|
| Capture | Fixed 8-second microphone recording | Complete imported/shared recording via `CaptureAdapter` |
| Whisper | CPU `int8`; all segments flattened | GPU-capable configuration, chunking, timestamps, progress |
| Detection | Any hard keyword immediately returns SCAM | Context-aware rules: request, negation, speaker, urgency, and evidence |
| Model output | Fragile substring JSON extraction | Schema validation, value bounds, retry, versioned contract |
| Explanation | Summary plus unlocated reasons | Evidence with start/end timestamps and transcript quote |
| Decision | SAFE/SUSPICIOUS/SCAM and FORWARD/WARN/BLOCK | Low/Medium/High advisory risk with user control |
| History | One isolated clip | Calls grouped by person with repeated-pattern analysis |
| Failure | Generic SUSPICIOUS fallback | Explicit unavailable/error state, never silent accusation |

The most serious current false-positive example is: “Your bank will never ask for your OTP; do not share it.” The hard keyword override returns SCAM even though the statement is safety advice. The new engine must evaluate who requested what, not merely whether a word appeared.

# VoiceShield Semester 2 architecture

## Week 7 implemented path

```mermaid
flowchart TD
    A[Samsung recording or audio file] --> B[CaptureAdapter]
    B --> C[App-private audio copy]
    C --> D[Filename metadata parser]
    D --> E[Persistent CallRecord index]
    E --> F[Person grouping and call history]
```

The adapter boundary prevents the application from depending on a single capture technique. The current adapters use Android content URIs. A future supported OEM or controlled-VoIP adapter must produce the same `CapturedAudio` object. Samsung filenames provide the person name and original call time without contacts or call-log access; the user can correct an inaccurate name manually.

## Planned analysis path

```mermaid
flowchart TD
    A[Complete local recording] --> B[Audio validation and chunking]
    B --> C[Faster-Whisper segments]
    C --> D[Timestamped transcript]
    D --> E[Rules plus Gemma analysis]
    E --> F[Evidence and Low/Medium/High risk]
    F --> G[Per-call report and person history]
```

The local laptop is the first trusted analysis host. The S23 FE holds the user interface and captured-call index; Faster-Whisper and Ollama/Gemma run locally on the Windows laptop until on-device performance is proven practical.

## Trust boundaries

| Boundary | Week 7 treatment |
|---|---|
| User-selected audio | Copied immediately to app-private storage |
| Android share URI | Read only for the explicit import; no broad file permission |
| Stored recordings | Excluded from cloud backup/device transfer |
| Call-screening role | Always allows calls; stores only timestamp, direction, and whether a handle existed |
| Person label | Parsed from the user-selected filename or entered manually; contacts are never read |
| Analysis output | Not trusted until schema validation and evidence checks are added |

## Data model direction

`CallRecord` separates person, capture route, direction, analysis status, and risk. `CallHistoryOrganizer` groups repeated calls by normalized person name while keeping unknown recordings separate. Later weeks add transcript segments, indicators, analysis runs, and aggregate person-risk summaries without changing the capture layer.

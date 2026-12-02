# Benchmarks

Every number here is measured, never estimated. Each table says which device it came from.
Emulator numbers are only for development and are marked as such: they say nothing about a real phone.

Helper commands are in [`scripts/bench.sh`](scripts/bench.sh).

## Devices

| Device | Chipset | RAM | Android | Notes |
|---|---|---|---|---|
| _pending: budget phone (Helio G85 / Unisoc T7250 class, 4 GB)_ | | | | |

Record with `scripts/bench.sh device`.

## Offline proof

| Check | Result |
|---|---|
| `scripts/bench.sh permissions app-release.apk` shows no `android.permission.INTERNET` | Pass (release APK, 2026-12-02) |
| Every feature works in airplane mode with Wi-Fi off | _pending_ |

## Text chat (Gemma 3 1B IT, Q4_K_M, llama.cpp CPU)

Settings: context 2048, Auto threads, mmap on, temperature 0.7, top-k 64, top-p 0.95.

### Cold start (launch → model ready), 3 runs, median

| Device | Run 1 | Run 2 | Run 3 | Median |
|---|---|---|---|---|
| | | | | |

### Speed, 5 fixed prompts × 3 runs, median

TTFT = time from tapping send to the first token on screen. Decode speed excludes prompt evaluation.

| # | Prompt | TTFT (s) | Decode (tok/s) | Prompt eval (tok/s) | Reply tokens |
|---|---|---|---|---|---|
| 1 | Short: `What is the capital of India?` | | | | |
| 2 | Long: `Explain how a refrigerator works, step by step, for a 12-year-old.` | | | | |
| 3 | Hindi: `भारत की राजधानी क्या है?` | | | | |
| 4 | Follow-up (after #1): `And what is its population?` | | | | |
| 5 | List: `Give me 5 tips to save battery on my phone.` | | | | |

### Memory

| Moment | PSS (MB) |
|---|---|
| Idle, model loaded | |
| Peak during generation | |

Record with `scripts/bench.sh mem` while chatting (MB = 10⁶ bytes). Target: under about 1.5 GB on a 4 GB phone.

### Stability

| Check | Result |
|---|---|
| 20-turn conversation, no crash or out-of-memory | |
| Switch apps and come back during generation | |
| Lock and unlock the screen during generation | |
| Low memory: open heavy apps, return, model reloads cleanly | |
| Heat: decode tok/s on turn 1 vs turn 20 | |

## Development emulator (not a benchmark)

These come from an Android emulator on an Apple M1 Pro laptop. They show the app works end to end;
they say nothing about how fast a phone is.

Emulator: Android 16 (API 36), arm64, 4 vCPUs, 4 GB RAM, Hypervisor.framework. Native code built in Release mode,
Auto threads = 2. Date: 2026-12-02.

| Check | Result |
|---|---|
| Model load (warm file cache) | 0.9–3.1 s |
| Model load (cold, first launch) | 12.3 s |
| "Explain how a rainbow forms" (41 prompt tokens) | TTFT 0.9 s, 28.8 tok/s decode |
| Follow-up turn | 79 of 98 prompt tokens reused from the KV cache, TTFT 0.6 s |
| Hindi prompt `मुझे एक छोटी कहानी सुनाओ` | Coherent Hindi story, TTFT 0.8 s, 30.2 tok/s |
| Stop during a long reply | Stops at once, reply marked "stopped" |
| Airplane mode on | Load, chat, Hindi and stop all work |
| App PSS, model loaded | about 1.5 GB (dumpsys) |
| Release APK size | 8.8 MB (model not included) |

What the emulator taught us:

- **Thread count matters more than anything else.** With 4 threads on 4 vCPUs the same prompt ran at
  1.8 tok/s; with 2 threads at 23.6 tok/s. llama.cpp's threads wait for each other after every layer, so
  when the UI thread takes a core, everything stalls. The app therefore picks threads from the core layout
  (`CpuThreads.kt`): fast cores only, two cores left free, at most 4.
- **Compute buffer.** With a 512-token micro-batch llama.cpp reserved a 527 MiB compute buffer (Gemma 3's
  vocabulary is 262k tokens). A 128-token micro-batch brings it to 132 MiB.
- **Low RAM.** On a 2 GB emulator image with Google apps, the system swapped heavily and decoding dropped
  to under 2 tok/s. A 4 GB device is the realistic minimum.

Quality note: Gemma 3 1B is small. It writes fluent English and Hindi but makes factual mistakes in longer
answers (in one test essay it credited Robert Fulton's steamboat to the history of trains).

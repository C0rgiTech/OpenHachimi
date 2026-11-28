# hachimi.dll — functional code

- Source: `src/main/resources/assets/hachimi/native/hachimi.dll` (x64 PE, MinGW-compiled, MD5 `41283a165f8be0000a5b43c3a9811c01`)
- Tool: IDA Professional 9.4 (headless `idat.exe`) + Hex-Rays; strings were decrypted by an IDAPython script that reads the raw bytes
- `hachimi_overlay.c`: the functional code, hand-cleaned from Hex-Rays output with the original address of each function marked

## What it does

An OBS overlay window. Java calls `create` to make a borderless popup window (layered, topmost, click-through, never takes focus, hidden from the taskbar). `attach` makes it follow the game window's client area, and the overlay is hidden whenever the game is not the foreground window. `blit` premultiplies the alpha of the Java `int[]` ARGB pixels and draws them onto the window with `UpdateLayeredWindow`.

Note: `isExcluded` only returns a flag that `create` hard-codes to 1. SetWindowDisplayAffinity is neither imported nor resolved dynamically anywhere, so the window is **not actually excluded from screen capture**.

## String encryption (decrypted)

Algorithm: byte i is XORed with `v ^ (v >> 15)` (low 8 bits), where `v = i*0x27D4EB2F - 0x2691AE19` (uint32). Each string is decrypted on first use into a `.bss` slot with an "already decrypted" flag.

| Ciphertext | Plaintext |
|---|---|
| 0x272DAA4E0 | `hachimi/NativeCore` |
| 0x272DAA4A0 | `net/minecraftforge/common/internal/util/ClassHelper` (decoy name) |
| 0x272DAA578 / 488 | `registerNative` |
| 0x272DAA548 / 458 | `registerCrypt` |
| 0x272DAA518 / 428 | `registerGuard` |
| 0x272DAA500 / 530 / 560 / 470 / 440 / 410 | `(Ljava/lang/Class;)V` |
| 0x272DAA5F0 / 5ED | `guardCheck` / `()I` |
| 0x272DAA600 / 5FA | `hash64` / `([BJ)J` |
| 0x272DAA59F / 599 | `nSha256` / `([B)[B` |
| 0x272DAA5C6 / 5B0 | `nEncode` / `(Ljava/lang/String;)[B` |
| 0x272DAA5E6 / 5D0 | `nDecode` / `([B)Ljava/lang/String;` |
| 0x272DAA590 / 586 | `selfCheck` / `()Z` |

The overlay class names, method names and `registerOverlay` are plaintext.

## Removed (protection layer, registered on `hachimi/NativeCore`)

| Java method | Implementation | Notes |
|---|---|---|
| `registerNative(Class)` | sub_272DA3300 | Registers `guardCheck ()I` → sub_272DA2800 (`jmp sub_272DA2570`) and `hash64 ([BJ)J` → sub_272DA2810 (FNV-1a over a byte[]) on the given class |
| `registerCrypt(Class)` | sub_272DA2EF0 | Registers `nSha256` → sub_272DA2970 (SHA-256 is inferred from the rotation constants; the K table was not checked), plus `nEncode` / `nDecode` → sub_272DA2A50 / sub_272DA2B90 (XOR 0x42 on each byte) |
| `registerGuard(Class)` | sub_272DA2D70 | Registers `selfCheck ()Z` → sub_272DA2D20: anti-debug score ≤ 39 and an FNV-1a hash of its own executable memory matching the first run |
| `HachimiBindCore(env, cls)` export | 0x272DA35B0 | Registers the 4 `registerXxx` methods above on any class it is given |
| `EnvironmentHelper_*` exports | 0x272DA4B00–4BB0 | Duplicate copies of the overlay functions under a decoy Forge class name |

Anti-debug scoring (sub_272DA2570, total > 39 fails):

| Check | Points |
|---|---|
| IsDebuggerPresent | 10 |
| CheckRemoteDebuggerPresent | 10 |
| PEB BeingDebugged / NtGlobalFlag & 0x70 | 15 |
| DR0–DR3 hardware breakpoints | 20 |
| rdtsc timing | 5 |
| Parent process on the blacklist | 25 |
| More than 200 threads | 5 |
| Own executable section is writable | 30 |
| PEB FlsCallback non-null | 10 |

Parent-process blacklist: x64dbg, x32dbg, ollydbg, idaq, idaq64, ida, ida64, windbg, cdb, ntsd, dnspy, cheatengine-x86_64, processhacker, procmon, procmon64, api_monitor, apimonitor-x64, frida-server (all `.exe`).

## Anomalies seen in the binary

- `attach` is registered with two signatures: the table in `registerOverlay` uses `(JJII)Z`, the table in `JNI_OnLoad` uses `(JJ)Z`. The implementation reads 4 arguments.
- `hide` does not clear the `visible` flag; only the hide path inside `attach` clears it.

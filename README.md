# OPEN-JVMTP

> [!IMPORTANT]
> **Not worth it.** Worst obf in the world — 30 minutes work. Full deobfuscated, readable, pure-Java JVMTP source code (83 classes) with zero native libraries and zero C/C++ wrappers.

[![Discord](https://img.shields.io/badge/Discord-Join%20Server-5865F2?style=for-the-badge&logo=discord&logoColor=white)](https://discord.gg/JyPtHQdf7W)

**Discord:** https://discord.gg/JyPtHQdf7W

---

## DEOBF?

| | | | |
| :---: | :---: | :---: | :---: |
| <img src="assets/deobf-1.png" width="200" alt="DEOBF? 1"> | <img src="assets/deobf-2.jpg" width="200" alt="DEOBF? 2"> | <img src="assets/deobf-3.jpg" width="200" alt="DEOBF? 3"> | <img src="assets/deobf-4.jpg" width="200" alt="DEOBF? 4"> |

---

## Overview

| Item | Details |
| :--- | :--- |
| **Target** | JVMTP — pure Java deobfuscated build kit (no native library, no decompiler required) |
| **Source** | 83 Java source files under `src/` (`Main-Class: me.jumanji144.jvmtp.PublicMain`) |
| **Dependencies** | Pinned in `lib/` (`asm-9.8.jar`, `asm-tree-9.8.jar`, `asm-analysis-9.8.jar`, `flatlaf.jar`) |
| **Requirements** | JDK 22 or newer |

## Build & Run

```powershell
.\gradlew.bat build
```

```bash
./gradlew build
```

```powershell
java -jar build\libs\open-jvmtp.jar --help
java -jar build\libs\open-jvmtp.jar --whoami
java -jar build\libs\open-jvmtp.jar <input.jar> <config.conf> <output.jar>
```

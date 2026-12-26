# Research 1 — Standalone Android Build Toolchain (Java → DEX)

**Scope:** A Java-source-to-Android-DEX toolchain that runs *inside our Android application*, with **no Gradle, no installed JDK, no external computer/build server**, controlled entirely by our own code. Only the Java compiler and DEX converter (and their direct integration) are covered; resource compilation (`aapt2`), APK packaging and signing are outside scope except where they impose a constraint on the Java→DEX stage.

**Evidence standard:** Every claim below is tied to an official repository, official documentation, a published on-device implementation, or direct inspection of published artifacts. Desktop compatibility is never treated as Android compatibility. Where something is unverified on a real device, it is marked as such.

## Executive summary

A practical, evidence-backed toolchain exists and has already been shipped in production-quality on-device IDEs:

> **Eclipse Compiler for Java (ECJ) → `.class` bytes → D8 → `.dex`**, both embedded as pure-Java libraries dexed into the host APK and invoked in-process on ART (or in a forked `dalvikvm` process for large passes).

- **Recommended baseline:** `org.eclipse.jdt:ecj:3.26.0` (EPL-2.0, Java 8 bytecode, `-1.8` language level) + `com.android.tools:r8:8.2.42` (D8 entry point, BSD-3-Clause/Apache-2.0 headers), targeting `minSdk 26`, with `android.jar` as `-bootclasspath`, `core-lambda-stubs.jar` on the ECJ classpath, `-proc:none` initially, and content-hash dex caching. This exact combination is used on-device by Buildora (API 26+, no JDK for compilation).
- **Why not OpenJDK `javac`:** requires a substantial ART port of JDK internals (`javax.tools`, `javax.lang.model`, `jdkx.*`, `com.sun.tools.javac`) — AndroidIDE's `nb-javac-android` proves it is possible but at high maintenance cost (GPL-2.0).
- **Why not Janino:** it can emit `.class` files on Android but its author states it cannot load them on ART, and its language support excludes generics type inference, lambdas, method references, `var`, and multi-catch — disqualifying for modern Android Java.
- **Why D8, not `dx`:** `dx` is legacy/superseded, lacks Java 8 desugaring (lambdas, interface default/static methods), and is slower. D8 is a small, stable, public `@KeepForApi` Java API that runs in-process on ART with structured diagnostics.

---

## 1. Runtime reality on Android (constraints that decide the design)

| Fact | Consequence for the toolchain |
| --- | --- |
| ART executes DEX, not JVM `.class` bytecode; Android has no `java` or `javac` executable to fork and no `javax.tools.ToolProvider.getSystemJavaCompiler()` | Both compiler and dexer must be **pure Java libraries dexed into the host APK** and called programmatically (in-process, or via forked `dalvikvm` with the app's dex on `-cp`). |
| Android's core library omits `javax.tools`, `javax.lang.model`, `javax.annotation.processing` (JSR 269), `java.lang.invoke.LambdaMetafactory`, `java.lang.Runtime$Version`, `java.lang.StackWalker`, `java.lang.ClassValue`, `javax.xml.stream`, `java.beans.Introspector` | ECJ's batch compiler works without JSR 269 (`-proc:none`), but lambdas require a `LambdaMetafactory` compile stub; annotation processing requires shipping the OpenJDK `java.compiler` API; newer ECJ/R8 builds need ASM bytecode relocation to compatibility shims. |
| API-gated JDK methods: `java.nio.file.*` and `java.lang.invoke.*` from API 26, `java.util.stream.*`/`java.util.function.*` from API 24, `InputStream.readAllBytes()` / `Collection.toArray(IntFunction)` / `ByteArrayOutputStream.toString(Charset)` from API 33, `String.formatted` / `Class.isRecord` / `Class.isSealed` from API 34 | `minSdk 26` is the practical floor for modern ECJ/D8. R8 ≥ 9.x needs ART bytecode patches to run below Android 13 (documented in CodeAssist). |
| App-process managed heap is capped by `dalvik.vm.heapgrowthlimit` (~128 MB) or `dalvik.vm.heapsize` with `android:largeHeap` (~576 MB on CodeAssist's test device); a forked `dalvikvm` is not a zygote app process and reached ~1.5 GB `-Xmx` in CodeAssist measurements | In-process D8/ECJ is viable for normal projects, but whole-program R8 and large dex merges must be chunked, cached, or offloaded to a forked VM to avoid OOM. |
| `java.lang.invoke.LambdaMetafactory` is absent from `android.jar`; D8 desugars `invokedynamic` lambdas itself | Add `core-lambda-stubs.jar` only to ECJ's compile classpath; never package it into the output DEX. |
| Java 8 desugaring in D8 supports lambdas, method references, default/static interface methods, repeating annotations, try-with-resources; `MethodHandle.invoke`/`invokeExact` require `minSdk ≥ 26`; Java 8+ *library APIs* (e.g. `java.util.stream.*` on older releases) require core-library desugaring (`desugar_jdk_libs`) | Target Java 8 source/bytecode (`-1.8`) and `minSdk 26`; treat Java 9+ language/API features as out of scope for the baseline. |

Sources: [Android Java 8 support](https://developer.android.com/studio/write/java8-support), [Buildora `Toolchain.java`](https://github.com/TanzirEren/Buildora/blob/main/app/src/main/java/com/tenix/buildora/build/Toolchain.java), [CodeAssist `ArtPatchPass.kt`](https://github.com/tyron12233/CodeAssist/blob/main/build-logic/src/main/kotlin/dev/ide/build/kotlinc/ArtPatchPass.kt), [CodeAssist `build.gradle.kts`](https://github.com/tyron12233/CodeAssist/blob/main/app/ide-android/build.gradle.kts), [CodeAssist build system docs](https://tyron12233.github.io/CodeAssist/build-system.html).

---

## 2. Java compiler implementations

### 2.1 Eclipse Compiler for Java (ECJ) — recommended

| Item | Finding |
| --- | --- |
| **Official repository** | [eclipse-jdt/eclipse.jdt.core](https://github.com/eclipse-jdt/eclipse.jdt.core), module `org.eclipse.jdt.core.compiler.batch` (deployed as `ecj.jar`). Maven Central: `org.eclipse.jdt:ecj` ([3.26.0](https://repo1.maven.org/maven2/org/eclipse/jdt/ecj/3.26.0/ecj-3.26.0.jar), [3.40.0](https://repo1.maven.org/maven2/org/eclipse/jdt/ecj/3.40.0/ecj-3.40.0.jar), latest 3.47.0). |
| **Documentation** | [JDT Core Programmer Guide / ECJ](https://wiki.eclipse.org/JDT_Core_Programmer_Guide/ECJ/), [Using the batch compiler](https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.user/tasks/task-using_batch_compiler.htm), [BatchCompiler API](https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.isv/reference/api/org/eclipse/jdt/core/compiler/batch/BatchCompiler.html). |
| **Runtime requirements** | Pure Java; **JRE only, no JDK**; no runtime dependencies (`org.eclipse.jdt.core.compiler.batch` has no runtime dependencies, optional compile-time Ant adapter). JSR-199 (`javax.tools`) / JSR-269 (`javax.annotation.processing`) support is optional and needs a 1.6+ VM. JCK-compliant JLS implementation; supports incremental compilation and error recovery (can produce bytecode for code with unresolved errors). |
| **Runs directly on Android?** | **Yes — proven.** Termux's [`packages/ecj/ecj`](https://github.com/termux/termux-packages/blob/master/packages/ecj/ecj) invokes `dalvikvm -Xmx256m -cp .../share/dex/ecj.jar org.eclipse.jdt.internal.compiler.batch.Main -proc:none -7 -cp .../share/java/android.jar "$@"` — ECJ dexed into a jar and executed on ART with no JDK. Buildora bundles ECJ 3.26.0 dexed in its APK and runs `BatchCompiler.compile(...)` in-process on API 26+. CodeAssist uses a patched ECJ 3.40.0 on ART. |
| **JDK / JVM / ART / native** | No JDK, no JVM launcher, no native libraries. Requires ART (API 26+ recommended) plus the Android compatibility shims listed below. |
| **License** | **EPL-2.0** ([Maven POM](https://central.sonatype.com/artifact/org.eclipse.jdt/ecj/3.47.0)). |
| **Android adaptations required** | 1. **Dex the ECJ jar** (`D8 --min-api 26`); keep resource files (`messages.properties`, `parser*.rsc`, `readableNames.props`) — Termux's [`build.sh`](https://github.com/termux/termux-packages/blob/master/packages/ecj/build.sh) explicitly repackages them into `ecj.jar`.<br>2. **Provide `android.jar` as `-bootclasspath`**; Termux strips `resources.arsc`, `res`, `assets` and re-zips classes so JDT can read it.<br>3. **Lambda stubs:** add `core-lambda-stubs.jar` (declares `java.lang.invoke.LambdaMetafactory`) to the compile classpath; Buildora embeds this tiny jar as base64 in [`Toolchain.java`](https://github.com/TanzirEren/Buildora/blob/main/app/src/main/java/com/tenix/buildora/build/Toolchain.java) and notes that D8 desugars the resulting `invokedynamic` so the stub is never packaged.<br>4. **Disable or shim APT:** `-proc:none` avoids `javax.*` entirely; otherwise ship the OpenJDK `java.compiler` API (`javax.tools`, `javax.lang.model`, `javax.annotation.processing`) as Buildora does ([`THIRD_PARTY_NOTICES.md`](https://github.com/TanzirEren/Buildora/blob/main/THIRD_PARTY_NOTICES.md)).<br>5. **Modern ECJ (Java 17 builds):** ECJ moved to a Java 17 runtime in 4.28 M1 ([eclipse.jdt.core#886](https://github.com/eclipse-jdt/eclipse.jdt.core/issues/886)). Direct artifact inspection shows ECJ 3.26.0 classes are Java 8 (major 52) while ECJ 3.40.0 classes are Java 17 (major 61) and reference `java.lang.Runtime$Version` (absent on ART). CodeAssist resolves this with an ASM relocation of `java/lang/Runtime$Version` → `dev/ide/lang/jdt/compat/RuntimeVersion` ([`android/art-compat/build.gradle.kts`](https://github.com/tyron12233/CodeAssist/blob/main/android/art-compat/build.gradle.kts)).<br>6. **Large compiler stack:** Buildora's [`CompilerWorker.java`](https://github.com/TanzirEren/Buildora/blob/main/app/src/main/java/com/tenix/buildora/build/CompilerWorker.java) runs `BatchCompiler.compile` on a dedicated thread with a 512 MB stack (ART needs more stack than HotSpot for deeply nested expressions) and supports cancellation via `CompilationProgress.isCanceled()`. |
| **Integration complexity** | **Low–medium.** Single 3 MB jar, simple CLI or programmatic API, structured `IProblem` diagnostics, explicit progress/cancellation hook. |
| **Known limitations** | Termux pins **ECJ 4.12** as "the last known to work on Android 7–8"; ECJ 4.7.2 failed on Android 5/6 with `NoClassDefFoundError` in `ClasspathLocation.getModuleNames` involving generated lambdas ([termux-packages#2717](https://github.com/termux/termux-packages/issues/2717)). On API 26+ with the shims above, Java 8 language level is proven. Annotation processors depending on `com.sun.tools.javac` internals (e.g. Lombok) do not work on ART; Room/Hilt/Dagger processors are described by Buildora as unverified/experimental on ART. `--release` handling on modern ECJ needs the `Runtime.Version` shim. |

### 2.2 Ported OpenJDK `javac` (`nb-javac-android` / AndroidIDE) — high-cost alternative

| Item | Finding |
| --- | --- |
| **Official repository** | [AndroidIDEOfficial/nb-javac-android](https://github.com/AndroidIDEOfficial/nb-javac-android) (archived, merged into [AndroidIDEOfficial/AndroidIDE](https://github.com/AndroidIDEOfficial/AndroidIDE), `composite-builds/build-deps/{java-compiler,jdk-compiler,javac,jdk-jdeps}`); upstream [NetBeans nb-javac](https://github.com/apache/netbeans). Docs: [AndroidIDE Developer Guide](https://docs.androidide.com/developer/index.html). |
| **Runtime requirements** | Runs on ART **without an installed JDK**, but requires porting JDK compiler internals and javax APIs (`javax.lang.model`, `javax.tools`, `jdkx.annotation.processing.*`, `jdkx.lang.model.*`, `jdkx.tools.*`) plus classpath scanning fixes. AndroidIDE's docs call it "JDK 17's Java Compiler ported for Android (based on nb-javac)". This project already carries a narrow set of such `jdkx.*` shims. |
| **Runs directly on Android?** | **Yes** (AndroidIDE uses it for Java language server/compilation support), but the standalone fork is archived with the note "might need to do some modifications"; its [issue #1](https://github.com/AndroidIDEOfficial/nb-javac-android/issues/1) reports classpath-jar recognition failures on a test app. |
| **License** | **GPL-2.0** ([repo metadata](https://github.com/AndroidIDEOfficial/nb-javac-android)); upstream OpenJDK code is GPL-2.0 with Classpath Exception. |
| **Adaptations / complexity** | **High.** Requires maintaining a forked JDK compiler and a large API-compatibility surface across Android API levels; heavier dex size and slower builds than ECJ. |
| **When to choose** | Only if exact `javac` semantics (JDK 17 language level, specific `com.sun.tools.javac` APIs) are a hard requirement and the maintenance budget exists. |

### 2.3 Janino — lightweight but disqualified

| Item | Finding |
| --- | --- |
| **Official repository / docs** | [janino-lts/janino](https://github.com/janino-lts/janino) (continuation of archived [janino-compiler/janino](https://github.com/janino-compiler/janino)), [project site](https://janino-compiler.github.io/janino/), [Android issue #191](https://github.com/janino-compiler/janino/issues/191). |
| **Runtime requirements** | JRE 7+ (3.1.x: Java 8+), no JDK, zero third-party dependencies, ~460 KB jar; compiles in memory. |
| **Runs directly on Android?** | **Not usable as an IDE compiler.** The author's response to issue #191: *"On android, Janino can certainly generate .class files, but cannot load them into the VM. Effectively, Janino is of little to no use on Android."* Our pipeline would dex rather than load the classes, so bytecode generation is not blocked by that specific issue — but the language gap is decisive. |
| **License** | **BSD-3-Clause** (formerly "New BSD License", [changelog](https://janino-compiler.github.io/janino/changelog.html)). |
| **Limitations** | Generics type arguments parsed but ignored (manual casts required); lambdas, method references, multi-catch, `var`, modules, repeatable/type annotations, diamond with inner classes are parsed but **not compilable**; type inference for generic instance creation not implemented. |
| **Verdict** | Cannot compile idiomatic Java 8 / AndroidX code. Reject. |

### 2.4 Other candidates considered

- **Eclipse JDT Core (`org.eclipse.jdt.core`)** is the OSGi/IDE layer around ECJ; it pulls Eclipse runtime/OSGi dependencies (including `java.lang.StackWalker` on ART, which CodeAssist must relocate). Use only `org.eclipse.jdt.core.compiler.batch` (`ecj`).
- **Custom/embedded Java compiler from scratch or ASM-based source compiler**: no maintained implementation with full Java 8 JLS compliance suitable for Android; high risk and out of proportion.
- **Kotlin compiler (`kotlinc`)**: compiles Kotlin, not Java; requires its own large ART shim effort (documented in CodeAssist). Not part of this research question.

---

## 3. DEX compiler implementations

### 3.1 D8 — recommended

| Item | Finding |
| --- | --- |
| **Official repository** | [r8.googlesource.com/r8](https://r8.googlesource.com/r8/) ([GitHub mirror](https://github.com/google/r8)), entry point [`src/main/java/com/android/tools/r8/D8.java`](https://r8.googlesource.com/r8/+/refs/heads/main/src/main/java/com/android/tools/r8/D8.java), [`D8Command.java`](https://r8.googlesource.com/r8/+/refs/heads/main/src/main/java/com/android/tools/r8/D8Command.java), [`BaseCommand.java`](https://r8.googlesource.com/r8/+/refs/heads/main/src/main/java/com/android/tools/r8/BaseCommand.java). Maven: `com.android.tools:r8` on Google Maven ([README](https://r8.googlesource.com/r8/+/refs/heads/main/README.md)). Android docs: [d8](https://developer.android.com/tools/d8). |
| **Runtime requirements** | Pure Java; **no JDK, no `java` launcher, no native libraries**. Public API: `D8.run(D8Command)` or `D8.run(D8Command, ExecutorService)`; `D8Command.builder(DiagnosticsHandler)` with `addProgramFiles`, `addClassProgramData(byte[], Origin)`, `addProgramResourceProvider`, `addLibraryFiles`, `addClasspathFiles`, `setMinApiLevel`, `setMode(DEBUG/RELEASE)`, `setOutput(Path, OutputMode)`. |
| **Runs directly on Android?** | **Yes — proven.** Buildora uses `com.android.tools:r8:8.2.42` in-process on API 26+ via `D8Command.builder(handler)` → `D8.run(...)` with `DiagnosticsHandler` ([`BuildEngine.java`](https://github.com/TanzirEren/Buildora/blob/main/app/src/main/java/com/tenix/buildora/build/BuildEngine.java)). CodeAssist uses `r8:9.5.29` in-process via [`D8InProcessDexer.kt`](https://github.com/tyron12233/CodeAssist/blob/main/android/android-support/src/main/kotlin/dev/ide/android/support/tools/D8InProcessDexer.kt) on `minSdk 26`, and Termux uses D8 to dex `ecj.jar`. |
| **JDK / JVM / ART / native** | **ART** (or JVM on host for bootstrapping). No JDK. D8 dexes its own jar on the build host once, then the embedded dex runs on ART. |
| **License** | Repository [`LICENSE`](https://r8.googlesource.com/r8/+/refs/heads/main/LICENSE) is **BSD-3-Clause**; many source files carry Apache-2.0 headers; the published `r8` artifact relocates third-party dependencies (Guava, ASM, fastutil, jopt-simple, commons) with their own licenses. Buildora's notices list "R8/D8 (BSD-3)"; review the artifact's `LICENSE`/`NOTICE` files for distribution. |
| **Adaptations required** | 1. Dex `r8.jar` into the host APK (`--min-api 26`) — or into a standalone `r8.dex.zip` asset for a forked `dalvikvm` (CodeAssist's `bundleR8DexAsset`).<br>2. Pass `android.jar` via `addLibraryFiles` / `addLibraryResourceProvider` so desugaring can resolve the Android bootclasspath.<br>3. Use `DiagnosticsHandler` to capture structured errors/warnings instead of stdout.<br>4. Bound concurrency with `D8.run(command, executor)` (the builder has no public thread-count setter in recent versions).<br>5. For incremental pipelines, use `OutputMode.DexFilePerClassFile` + `setIntermediate(true)` + `setGlobalSyntheticsOutput(...)` at the archive step, then merge with `OutputMode.DexIndexed` + `addGlobalSyntheticsFiles(...)` (CodeAssist's proven flow).<br>6. Cache shared `ClassFileResourceProvider`s for `android.jar` (~26 MB) and library jars so repeated D8 invocations do not re-parse them.<br>7. On newer R8 versions, patch API 33+ calls (`InputStream.readAllBytes`, `Collection.toArray(IntFunction)`) if supporting Android < 13. |
| **Integration complexity** | **Low–medium** (small, stable `@KeepForApi` API; memory management and caching are the real work). |
| **Known limitations** | No shrinking/obfuscation (that is R8); Java 8 language desugaring only (Java 9+ library APIs need core-library desugaring/L8); `MethodHandle.invoke`/`invokeExact` unsupported below minSdk 26; 65,536-method limit per DEX file (native multidex from API 21+); in-process memory peaks on large dependency sets. Direct inspection of published jars: `r8-8.2.42.jar` main classes are Java 11 bytecode (major 55) with bundled relocated libs at major 49–52; `r8-9.5.29.jar` is major 55/52/49. Both reference `java.lang.invoke` (~420 / ~572 classes), `java.nio.file` (~102 / ~134), `java.util.stream` (~22 / ~21) — all available at API 26. |

### 3.2 R8 (shrinker + optimizer + dexer) — optional release stage

- **Same repository/artifact** as D8; `R8.run(R8Command)` consumes class files plus ProGuard configuration (`addProguardConfigurationFiles`, `setProguardMapOutputPath`, `setMinApiLevel`, `setMode(RELEASE)`). [R8 README](https://r8.googlesource.com/r8/+/refs/heads/main/README.md).
- **On-device evidence:** Buildora's [`Shrinker.java`](https://github.com/TanzirEren/Buildora/blob/main/app/src/main/java/com/tenix/buildora/build/Shrinker.java) runs `R8.run` in-process on ART with a built-in baseline keep-rules set (Activities, Services, Parcelable `CREATOR`, native methods, etc.) and writes `mapping.txt`. CodeAssist runs `R8InProcessShrinker` and, for whole-program optimization that exceeds the app heap, `R8Subprocess` via `dalvikvm64 -Xmx<n>m -cp r8.dex.zip`.
- **Extra Android adaptations:** R8's resource shrinker needs StAX (`javax.xml.stream` + `aalto-xml`), absent on ART ([CodeAssist `libs.versions.toml`](https://github.com/tyron12233/CodeAssist/blob/main/gradle/libs.versions.toml)); R8 9.5.29 calls API 33/34 methods that require ASM patching to shims below Android 13 ([`ArtPatchPass.kt`](https://github.com/tyron12233/CodeAssist/blob/main/build-logic/src/main/kotlin/dev/ide/build/kotlinc/ArtPatchPass.kt)).
- **Complexity:** **Medium–high** (keep rules, resource shrinking, mapping files, peak heap). Recommended only as an optional release/minify stage after D8 works.

### 3.3 `dx` (legacy) and standalone alternatives — rejected

- **`dx` (`com.android.dx.command.Main`, AOSP `platform/dalvik/dx`, historically in Android SDK `build-tools/lib/dx.jar`)**: the earliest proof of on-device Java→DEX was ECJ + `dx` inside an Android app ([StackOverflow #11223408](https://stackoverflow.com/questions/11223408/how-to-implement-a-java-compiler-and-dex-converter-into-an-android-app)), loading the result with `DexClassLoader`. `dx` is Apache-2.0 and pure Java, but superseded by D8, lacks Java 8 desugaring (lambdas/default methods), produces larger/slower DEX, and is no longer the platform dexer. Not recommended.
- **`dexlib2` / ASM-based custom DEX writer**: `dexlib2` reads/edits existing DEX files rather than compiling JVM `.class` bytecode to DEX; writing a compliant DEX backend (register allocation, try-catch ranges, desugaring, 65k method limits) from scratch is a large, high-risk project. Not a practical alternative.

---

## 4. Toolchain integration (compiler ↔ DEX converter)

### 4.1 Communication strategies

**Option A — Pure in-memory (recommended target architecture):**
ECJ's internal compiler API accepts `ICompilationUnit[]` (source `char[]` via `org.eclipse.jdt.internal.compiler.batch.CompilationUnit`) and delivers `CompilationResult` through `ICompilerRequestor`; each `ClassFile.getBytes()` yields JVM `.class` bytes directly ([ECJ in-memory compilation example](https://stackoverflow.com/questions/14226357/how-to-do-standalone-on-the-fly-in-memory-compilation-with-the-eclipse-compiler), [Apache Commons JCI `EclipseJavaCompiler`](https://commons.apache.org/proper/commons-jci/xref/org/apache/commons/jci/compilers/EclipseJavaCompiler.html), [JDT ECJ guide — `INameEnvironment`](https://wiki.eclipse.org/JDT_Core_Programmer_Guide/ECJ/)). Those bytes feed `D8Command.builder(handler).addClassProgramData(byte[], Origin)` ([`BaseCommand.java`](https://r8.googlesource.com/r8/+/refs/heads/main/src/main/java/com/android/tools/r8/BaseCommand.java), public `@KeepForApi` builder). `android.jar`, library jars and lambda stubs are supplied via a custom `INameEnvironment` (typically `FileSystem`) to ECJ and `addLibraryFiles`/`addClasspathResourceProvider` to D8. No temporary `.class` files are needed; DEX output can be written to an app-private directory or consumed via a `ProgramConsumer`.

**Option B — Staged class files (proven in production, lower risk):**
`BatchCompiler.compile(argv, out, err, CompilationProgress)` writes `.class` files into an incremental build cache → zip to `classes.jar` → `D8Command.builder(handler).addProgramFiles(...)`. This is exactly Buildora's flow (`-1.8 -encoding UTF-8 -nowarn -g -bootclasspath android.jar -classpath [lambdaStubs, classesDir, libs] -d classesDir`) and CodeAssist's flow (`compileJava` → jar → `dexBuilder`). It is easier to debug, plays well with annotation processors and disk-backed incremental state, and costs only local I/O.

**Recommendation:** Start with **Option B** (proven end-to-end on API 26+ with zero surprises), then move the project-class handoff to **Option A** once diagnostics/caching are stable. Library DEXing remains file/jar-based either way.

### 4.2 Incremental compilation and caching

- **Java source incrementality:** ECJ supports incremental compilation natively (Eclipse JDT docs / APK Builder study). Practical on-device implementation: fingerprint sources + `android.jar` + dependency jars (Buildora uses SHA-1 of `minSdk`, `android.jar` size/mtime, and the jar list in `IncrementalJava`), compute a dirty-file plan, and persist compiled class outputs and state. Deletions must invalidate dependent classes.
- **Dex incrementality:** (1) Per-class-file DEX archives via `OutputMode.DexFilePerClassFile` + `setIntermediate(true)` so only changed classes are re-dexed; (2) content-hash cache for immutable library JARs (Buildora keys by `minSdk|releaseMode|jar-description`; CodeAssist uses a shared cross-project content-addressed cache); (3) bucketed DEX merge keyed by a persisted per-bucket signature (AGP `DexMergingTask` model in CodeAssist); (4) shared, cached `ClassFileResourceProvider` instances for `android.jar` and classpath JARs to avoid re-indexing ~26 MB per invocation.
- **Desugaring classpath:** pass the full library universe as D8 `--classpath` (excluding the input jar itself) so interface-hierarchy desugaring resolves without "Type … not found, required for … desugaring" warnings.

### 4.3 Diagnostics and error reporting

- **ECJ:** `ICompilerRequestor.acceptResult(CompilationResult)` gives `IProblem[]` with source file, line number, error/warning severity, and message. For `BatchCompiler`, capture `PrintWriter` output and parse the standard `N. ERROR in <file> (at line <n>)` blocks (Buildora's `parseEcj`), or use `-json` if supported by the pinned ECJ version. Cancellation: `CompilationProgress.isCanceled()` is polled by `BatchCompiler.compile(...)`.
- **D8/R8:** implement `DiagnosticsHandler` (`error`, `warning`, `info`) and collect `Diagnostic.getDiagnosticMessage()` plus origin/position; `D8.run` throws `CompilationFailedException` on errors. Buildora and CodeAssist both use this handler-based approach rather than parsing stdout.
- **Unified model:** normalize both into `Diagnostic(file, line, severity, message, stage)` so editor squiggles and the build log share one pipeline.

### 4.4 Multithreading and memory consumption

- **Compiler thread:** run ECJ on a dedicated thread with an explicitly large stack (Buildora: 512 MB on ART; comments note 128 MB is plenty on a JVM). ART's default thread stack is smaller than HotSpot's and deeply nested expressions can overflow it. `BatchCompiler.compile` cannot be forcibly killed mid-thread; use `CompilationProgress` cancellation or an isolated Android process for untrusted/hanging annotation processing (Buildora's `IsolatedCompiler`).
- **Dexer concurrency:** `D8.run(command, executor)` with an `ExecutorService` sized from `Runtime.getRuntime().maxMemory()`; collapse to a single worker on tight heaps; cap `workers × threads` so parallel library dexing does not oversubscribe the CPU or heap (CodeAssist's `InProcessDexGate` permits).
- **Heap management:** request `android:largeHeap="true"`; avoid monolithic dex merges in-process; prefer bounded per-library/per-class archives; fork `dalvikvm` (`-cp <app.apk>` or a dedicated `r8.dex.zip`) for R8 or large merges when the app heap ceiling is hit. Never call user code via `System.exit` in-process (CodeAssist instruments `System.exit` in its dex-run sandbox; not needed for compilation itself).

### 4.5 Boundary note (out of scope but required for a real APK)

ECJ→D8 produces `classes*.dex` only. An installable APK additionally requires `android.jar` (compile-only bootclasspath, bundled or downloaded), an **Android-native `aapt2` ELF binary** for resource compilation/linking (`R.java` generation), APK packaging/alignment, and signing (`com.android.tools.build:apksig` is pure Java and runs on ART). Buildora's `targetSdk 28` is deliberately chosen because Android 10+ restricts executing binaries from app-private storage — a constraint to account for if bundling `aapt2`.

---

## 5. Comparison matrix

| Implementation | Type | Runs on ART without JDK? | Runtime required | License | Android adaptations | Integration complexity | Verdict |
| --- | --- | --- | --- | --- | --- | --- | --- |
| **ECJ 3.26.0 (`org.eclipse.jdt:ecj`)** | Java compiler | **Yes (proven)** | ART API 26+, dexed jar, `android.jar`, lambda stubs | EPL-2.0 | Dex jar; bootclasspath; lambda stubs; `-proc:none` or JSR-269 shim; large stack | Low–Medium | **Recommended** |
| **ECJ 3.40.0+** | Java compiler | Yes with patch (CodeAssist) | Same + `Runtime.Version` shim | EPL-2.0 | ASM relocation of `java.lang.Runtime$Version`; Eclipse runtime `StackWalker` shim | Medium | Alternative for newer Java syntax |
| **nb-javac-android / AndroidIDE** | Ported `javac` | Yes (AndroidIDE) | ART + extensive `jdkx.*`/`javax.*` shims | GPL-2.0 | Large JDK-internal port; classpath scanning fixes | High | Fallback only if exact `javac` needed |
| **Janino (3.1.x)** | Tiny Java compiler | Generates `.class`, cannot load on ART; language-incomplete | JRE 8+ | BSD-3-Clause | Would need dexing; still fails on generics/lambdas | Low (but disqualifying) | Reject |
| **D8 (`com.android.tools:r8`)** | DEX compiler | **Yes (proven)** | ART API 26+, dexed `r8.jar`, `android.jar` | BSD-3-Clause / Apache-2.0 headers | Dex jar; `DiagnosticsHandler`; shared providers; executor cap; ART patch for R8 ≥ 9.x below API 33 | Low–Medium | **Recommended** |
| **R8 (`com.android.tools:r8`)** | Shrinker + DEX | **Yes (proven)** | Same + StAX + more heap / forked VM | Same as D8 | Keep rules, StAX (`aalto-xml`), API 33/34 bytecode patches, fork for heap | Medium–High | Optional release stage |
| **`dx` (AOSP dalvik)** | Legacy DEX compiler | Yes (historically proven) | ART + `dx.jar` | Apache-2.0 | None, but no Java 8 desugaring | Low | Reject (deprecated) |

---

## 6. Recommended implementation and phased alternatives

**Recommended baseline (lowest risk, fully evidenced on API 26+):**
1. **ECJ `org.eclipse.jdt:ecj:3.26.0`** (Java 8 bytecode, EPL-2.0), dexed into the app; `BatchCompiler.compile` on a dedicated large-stack thread with `-1.8 -proc:none -bootclasspath <android.jar> -classpath <core-lambda-stubs.jar>:<classesDir>:<libs> -d <classesDir>`.
2. **D8 from `com.android.tools:r8:8.2.42`**, dexed into the app; `D8Command.builder(handler)` with `addProgramFiles(classes.jar)`, `addLibraryFiles(android.jar)`, `setMinApiLevel(minSdk)`, `setMode(DEBUG/RELEASE)`, `setOutput(outDir, OutputMode.DexIndexed)`; concurrency bounded via `D8.run(command, executor)`.
3. **Caching & diagnostics:** source/dependency fingerprint for incremental Java; SHA-1 content-hash cache for library DEX; `DiagnosticsHandler` + `IProblem`/`parseEcj` unified into one diagnostic list; `CompilationProgress` cancellation.
4. **Later upgrades:** switch the compiler→dexer handoff to `ClassFile.getBytes()` → `addClassProgramData(byte[], Origin)` (in-memory); add optional R8 minification for release builds with a forked `dalvikvm` fallback; if Java 11/17 language features are needed, move to ECJ 3.40.0 with the `Runtime.Version` ASM shim rather than porting `javac`.

**Explicit non-goals / unverified items:** Kotlin compilation, KSP/kapt, Gradle plugin execution, Lombok (`com.sun.tools.javac` internals), and Room/Dagger/Hilt annotation processors on ART are **not** established by the cited evidence (Buildora marks several as experimental/unverified on device). Do not assume they work simply because ECJ+D8 does.

---

## 7. Primary sources

**Official projects & documentation**
- Eclipse JDT Core / ECJ: https://github.com/eclipse-jdt/eclipse.jdt.core ; https://wiki.eclipse.org/JDT_Core_Programmer_Guide/ECJ/ ; https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.user/tasks/task-using_batch_compiler.htm ; https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.isv/reference/api/org/eclipse/jdt/core/compiler/batch/BatchCompiler.html ; https://central.sonatype.com/artifact/org.eclipse.jdt/ecj/3.47.0 ; https://github.com/eclipse-jdt/eclipse.jdt.core/issues/886
- R8 / D8: https://r8.googlesource.com/r8/ ; https://r8.googlesource.com/r8/+/refs/heads/main/README.md ; https://r8.googlesource.com/r8/+/refs/heads/main/LICENSE ; https://r8.googlesource.com/r8/+/refs/heads/main/src/main/java/com/android/tools/r8/D8.java ; https://r8.googlesource.com/r8/+/refs/heads/main/src/main/java/com/android/tools/r8/D8Command.java ; https://r8.googlesource.com/r8/+/refs/heads/main/src/main/java/com/android/tools/r8/BaseCommand.java ; https://r8.googlesource.com/r8/+/refs/heads/main/src/main/java/com/android/tools/r8/ProgramResourceProvider.java ; https://developer.android.com/tools/d8 ; https://developer.android.com/studio/write/java8-support
- nb-javac-android / AndroidIDE: https://github.com/AndroidIDEOfficial/nb-javac-android ; https://github.com/AndroidIDEOfficial/AndroidIDE ; https://docs.androidide.com/developer/index.html ; https://docs.androidide.com/tutorials/get-started.html
- Janino: https://github.com/janino-lts/janino ; https://janino-compiler.github.io/janino/ ; https://janino-compiler.github.io/janino/changelog.html ; https://github.com/janino-compiler/janino/issues/191

**On-device implementations (evidence of Android compatibility & adaptations)**
- Termux ECJ package: https://github.com/termux/termux-packages/blob/master/packages/ecj/build.sh ; https://github.com/termux/termux-packages/blob/master/packages/ecj/ecj ; https://github.com/termux/termux-packages/issues/2717
- Buildora (ECJ 3.26.0 + D8/R8 8.2.42, API 26+, no JDK): https://github.com/TanzirEren/Buildora ; https://github.com/TanzirEren/Buildora/blob/main/app/build.gradle ; https://github.com/TanzirEren/Buildora/blob/main/app/src/main/java/com/tenix/buildora/build/BuildEngine.java ; https://github.com/TanzirEren/Buildora/blob/main/app/src/main/java/com/tenix/buildora/build/CompilerWorker.java ; https://github.com/TanzirEren/Buildora/blob/main/app/src/main/java/com/tenix/buildora/build/Shrinker.java ; https://github.com/TanzirEren/Buildora/blob/main/app/src/main/java/com/tenix/buildora/build/Toolchain.java ; https://github.com/TanzirEren/Buildora/blob/main/THIRD_PARTY_NOTICES.md
- CodeAssist (ECJ 3.40.0 + R8 9.5.29 on ART, minSdk 26, ART shims & forked VM): https://github.com/tyron12233/CodeAssist ; https://tyron12233.github.io/CodeAssist/build-system.html ; https://github.com/tyron12233/CodeAssist/blob/main/android/android-support/src/main/kotlin/dev/ide/android/support/tools/D8InProcessDexer.kt ; https://github.com/tyron12233/CodeAssist/blob/main/android/art-compat/build.gradle.kts ; https://github.com/tyron12233/CodeAssist/blob/main/build-logic/src/main/kotlin/dev/ide/build/kotlinc/ArtPatchPass.kt ; https://github.com/tyron12233/CodeAssist/blob/main/app/ide-android/build.gradle.kts
- Historical ECJ + `dx` on Android: https://stackoverflow.com/questions/11223408/how-to-implement-a-java-compiler-and-dex-converter-into-an-android-app

**In-memory compilation interfaces**
- https://stackoverflow.com/questions/14226357/how-to-do-standalone-on-the-fly-in-memory-compilation-with-the-eclipse-compiler ; https://commons.apache.org/proper/commons-jci/xref/org/apache/commons/jci/compilers/EclipseJavaCompiler.html

**Artifact inspection performed for this report** (using published Maven Central / Google Maven jars, no codebase changes): `org.eclipse.jdt:ecj:3.26.0` → all 767 classes Java 8 (major 52); `org.eclipse.jdt:ecj:3.40.0` → all 801 classes Java 17 (major 61), constant-pool reference to `java/lang/Runtime$Version` in `Parser.class`; `com.android.tools:r8:8.2.42` → 4298 classes major 55 plus bundled relocated libs major 49–52; `com.android.tools:r8:9.5.29` → 5679 classes major 55 plus major 52/49.

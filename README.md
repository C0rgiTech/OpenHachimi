# OpenHachimi-1.21.11NeoForge

Minecraft 1.21.11 / NeoForge 21.11.48 运行时 Hachimi dump 的反混淆、重命名与反编译分析工程。

## 工程内容

- src/main/java/dev/openhachimi/：124 个 Java 源文件，覆盖映射表中的 255 个 class；匿名类与内部类由 CFR 合并在外层源码中。
- src/main/resources/：从运行中 JVM 导出的 58 项资源，包括 52 张 PNG、4 个 TTF、hachimi.dll 和 pack.mcmeta。
- RENAME_MAP.csv：255 个 class 的原名、新名、包名、置信标记和映射依据。参考已有 OpenHachimi 类名；新增类使用描述性命名，并在表中标为 new。
- provenance/mapping/：复现字节码重映射所需的 TSV 和说明 CSV。
- provenance/payload-meta/MANIFEST.MF：payload 原始 manifest。

## 重命名说明

模块名依据 1.21.11 类构造器中的实际显示名匹配参考项目。例如 RateHelper 按 KillAura 映射为 KillauraModule，FieldHelper 按 Velocity 映射为 VelocityModule。工具类根据当前版本的方法与字段职责对照参考实现；没有直接对应项的 15 个新类标为 new。内部类按外层类一并重命名。

本次重新映射修正了旧表中的功能错配：ScanHelper 对应 RotationUtil2，TokenHelper 对应 RaytraceUtil2，RenderHelper 对应 NativeStringUtil，SignalHelper 对应 2D RenderUtil，ResourceHelper 对应通知工具 Notifications。

## 处理记录

最终 class 字节来自 Minecraft 1.21.11 NeoForge JVM 中已加载类的 Instrumentation retransformation；255 个目标类全部成功。字符串 transformer 将 1,439 处 XOR 0x42 解码调用内联为明文；反编译源码中所有已确认无引用的 XOR 字节数组字段均已清理，当前扫描为 0。

主体源码由 CFR 0.152 导出；FontManager.java 使用 Vineflower 输出修复 CFR 生成的语法错误。资源来自运行中 Hachimi payload 的资源映射，并合并到 dump。字体资源路径已规范为 Minecraft 接受的小写路径。

## IntelliJ IDEA

使用 Gradle 导入本目录，目标 JDK 为 21，NeoForge 为 21.11.48。首次 Gradle 同步需要联网下载开发依赖。

这是运行时注入 payload 的反编译分析工程，原始 payload 没有常规 Forge @Mod 入口；loader 调用 EventDispatcherImpl.init() 完成初始化。工程用于浏览和分析源码，不是可直接运行的 mod。

已运行 compileJava：NeoForge 映射产物为 up-to-date，随后 javac 报 186 个反编译重构错误，主要涉及枚举、匿名类、捕获变量和泛型恢复。重命名映射与类覆盖数已单独核对；当前源码仍不能作为可编译重建版本。

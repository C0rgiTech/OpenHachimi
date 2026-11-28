# OpenHachimi-1.21.11NeoForge

Minecraft 1.21.11 / NeoForge 21.11.48 运行时 Hachimi dump 的反混淆、重命名与反编译分析工程。

---

## 笑点解析

> 项目名 `OpenHachimi`，包名 `dev.openhachimi`，类名全部叫 `XxxModule` / `XxxUtil` / `XxxHelper`——**半个字的"外挂"都没有**。
>
> 然后在 `README.md` 第一行，作者自己写：本工程是"[合成天下](https://www.minecraft.net/) 1.21.11 运行时 **Hachimi dump** 的反编译分析工程"。
>
> 而 Hachimi 是一个 [布吉岛](https://mcbjd.net/) PVP 外挂。
>
> 也就是说这套反 dump 体系的全部分量，落在"别让人看出这是外挂"这七个字上，然后作者在这份 dump 出来的工程里，第一句话就把答案写了。

顺手把剩下几个笑点列在这儿，省得读者自己抠：

1. **`net.minecraftforge.common.internal.util` 里塞了 255 个类。** 这包里没有一个类跟 Forge 有关，全是模块、渲染、旋转、字体、事件分发。作者指望分析者看见 `internal` 就跳过——而 `minecraftforge` 这个前缀在 NeoForge 项目里早就是历史遗留了，跟把自家户口本封面写上"国务院"是一个思路。
2. **`hachimi.dll` 的导出表。** 同一张表里，`Java_net_minecraftforge_common_internal_util_EnvironmentHelper_attach`（假名）和 `Java_hachimi_client_obs_NativeOverlay_attach`（真名）肩并肩躺着，中间还夹着 `hachimi.dll` 这个自己的文件名。编译时忘了 `-fvisibility=hidden`，或者根本没写 `.def`。
3. **`XOR 0x42`。** 密钥是 ASCII 里的 `B`。同一个 84 行的 `NativeStringUtil` 里还住着 SHA-256 派生 [AES-GCM](https://zh.wikipedia.org/wiki/%E9%AB%98%E7%BA%A7%E5%8A%A0%E5%AF%86%E6%A0%87%E5%87%86)，12 字节随机 IV。
4. **那个 `IntegrityCheck.isLoaded()`。** `try` 里 `return true`，`finally` 里 `return false`——一台永远回答"没有"的测谎仪。而它整个类 164 行，全项目零个调用点。
5. **反调试检测 `-javaagent`。** 而这个工程本身就是靠 `-javaagent` + Instrumentation `retransformation` 抠出来的，见下面《处理记录》第一条。它恨自己的出生方式。
6. **50 个模块，只有 35 个被 `new` 出来。** 搭路、杀戮光环、防击退、自动喝汤、自动末影珍珠、自动蜘蛛网、跳跃暴击、防减速、水晶光环——合成天下布吉岛外挂的全部核心，15 个全是尸体。而 `ModuleManager.onPreTick()` 为了给 `NoslowModule` 让路，把同一个列表遍历了两遍，`NoslowModule` 自己也在那 15 个里。
7. **848 行画一个方块计数器。** 配了 21 个 `float[]` 弹簧数组，10 个是六位数字每一位的独立动画状态。
8. **`ClickGUIRenderHelper` 1477 行，核心业务是画圆角。** 而它画出来的圆角还是有锯齿，得让 Agent 现场回填（`RenderContext.row` 按 GUI 像素行填条，GUI scale 2–3 时没有垂直抗锯齿）。
9. **186 个 `javac` 编译错误**，`README` 自己写在最后一节，笔迹工整。

完整评价在 [评-OpenHachimi-1.21.11.md](笑点解析-OpenHachimi-1.21.11.md)。

---

## 张馨芳之子如果不会写就来抄OpenHachimi

注意本项目原本的圆角锯齿多到可以砍树，在[无损音频 5.5](https://www.anthropic.com/claude-opus-5-5) 对齐进行2分钟的修改后修复了他的锯齿。

### 3. 模块注册表用反射扫描，别手敲 35 行

原作者的 `init()` 是 35 行手敲的 `modules.add(new XxxModule())`，这就是 15 个模块被漏掉的直接原因——**敲到第 35 行停下了。** 正确做法：

```java
// 1. 所有模块实现同一个无参构造
// 2. 用一份声明式清单（JSON / txt 一行一个类名），或者干脆扫包
List<String> names = Files.readAllLines(Paths.get("modules.txt"));
for (String n : names) {
    Class<? extends Module> c = Class.forName("dev.openhachimi.modules." + n).asSubclass(Module.class);
    Module m = c.getDeclaredConstructor().newInstance();
    modules.add(m);
    if (m.enabledByDefault) m.toggle();
}
```

清单文件漏一个模块，你**立刻就知道**；手敲 `modules.add` 漏一个，你要等到进游戏发现搭路没反应才可能想到。**原作者就是没想到。**

### 4. 渲染层总量控制

`BlockCounterDisplay` 848 行这个事不是说不能做动画，是说**优先级搞反了**。抄的时候给自己定个预算：

| 东西 | 合理上限 | 原作者 |
|---|---|---|
| 一个 HUD 组件 | 150–250 行 | 848 |
| 整个 ClickGUI | 600–900 行 | 1477（还带锯齿） |
| 一个功能模块（KillAura 这种） | 200–400 行 | 249（这个还行，但是死的） |
| 全套渲染工具类 | 1000–1500 行 | 3000+ |

写之前先问自己：**这个动画能不能删掉，删掉之后玩家会不会死。** 会死就留，不会死就删。

圆角抗锯齿的正确做法只有两条，别学原作者现场回填：

```java
// 方案 A：直接在物理像素上画，别在 GUI 逻辑坐标上画
// GUI scale 2 时，1 逻辑像素 = 2 物理像素，圆角边缘只有 2 级灰阶，必然锯齿
// 做法：临时把 pose 缩放到 scale(1/guiScale)，用物理像素坐标画圆角，画完弹栈

// 方案 B：用 SDF（有向距离场）画，一个 fragment shader 解决
// 圆角半径、边缘宽度都在 shader 里算，天然抗锯齿，还能顺手做 shadow / border
```

### 5. 那 15 个死模块，抄了也白抄

```
AutopearlModule  AutosoupModule  AutowebModule   CriticalsModule  CrystalauraModule
FastwebModule    FpsboostModule  InventoryrenderModule            KeepsprintModule
KillauraModule   MidpearlModule  NoslowModule    S08detectorModule
ScaffoldModule   VelocityModule
```

**这 15 个类里，有好几个写得很认真。** `ScaffoldModule` 749 行，有 `telly` / `snap` / `safeWalk` / `rotateSpeed` / `tellyTick` / `autoStuck` / `stuckMode` 全套设置项，有反射抓 `f_105210_` 再退回 `isDestroying` 的双重兜底，有自己一套 `PlayerMotionSimulator` 预测。`AutowebModule` 1703 行，八套内部状态机。`VelocityModule` 有包队列和 `FakeLag` 联动。

**但它们在 `ModuleManager.init()` 里没有位置，`INSTANCE` 永远是 `null`。** 抄之前先确认：`grep -rn "new ScaffoldModule" src/` 如果搜不到，这个类就是死的，抄过去还得自己接进列表、自己调通 `null` 检查、自己补 `hasTargetRotation` 的调用方。

**如果你要抄搭路、杀戮光环、防击退，抄的是源码里的逻辑，不是"这个项目已经能用了"。** 它不能。

### 6. 反 dump 一个字都别抄

`security` 包 676 行，全部作废：

- `AntiDebug` 检测 `-javaagent` → 你加了就是自己给自己判死刑，因为动态调试全靠它
- `IntegrityCheck` → 164 行零调用点，`isLoaded()` 的 `finally return false`
- `NativeLoader` → `JNI_OnLoad` 找的类名（`hachimi/NativeCore`、`.../ClassHelper`）跟持有类（`dev.openhachimi.security.NativeLoader`）对不上，六个 native 名字全部不匹配，一次都没注册成功过
- `ExceptionHandler` → 把 `setDefaultUncaughtExceptionHandler` 设成空实现，把你的所有 `hs_err` 和栈全部吞掉，**调试期绝对不要有这东西**

要保护自己的客户端，正确做法按成本排：

| 想法 | 实际成本 | 实际效果 |
|---|---|---|
| 用 ZKM / Allatori 混淆 | 几百到几千美元 | 有用，但 Java 混淆只是拖延 |
| 每个用户发不一样的水印 JAR | 要写构建流水线 | 有用，能追泄露源 |
| Native 层做逻辑（不是只做校验） | 高 | 有用，但会被 JVM 逆向啃 |
| `-javaagent` 检测 | 20 行 | 无用，改个启动参数就过 |
| 类名改名叫 `internal.util` | 255 次重命名 | 无用，`strings` 一扫就出 |
| `XOR 0x42` | 0 | 无用，跟明文没区别 |

### 7. 想直接抄这份 dump 当起点

```bash
git clone https://github.com/C0rgiTech/OpenHachimi   # 原项目
# 然后把本目录的 src/main/java/dev/openhachimi/ 覆盖进去
# RENAME_MAP.csv 里有 255 个原类名，对照着看哪个是哪个功能
```

抄的时候先修这四处，改完就是一个能跑的骨架：

1. `ModuleManager.init()` 改成扫清单，把那 15 个死模块接进去（**或者删掉，别留着**）
2. `ModuleEventBus` 加 `priority`，删掉双循环和 `instanceof`
3. `ExceptionHandler` 改成正常打印栈
4. 删掉整个 `security` 包，包括 `hachimi.dll`

---

## 工程内容

- src/main/java/dev/openhachimi/：反编译源码及 HachimiNeoForgeEntrypoint 适配入口，覆盖映射表中的 255 个 dump class。
- src/main/resources/：从运行中 JVM 导出的资源，包含 PNG、TTF、hachimi.dll、pack.mcmeta，以及供 NeoForge 开发运行识别的 META-INF/neoforge.mods.toml。
- RENAME_MAP.csv：255 个 class 的原名、新名、包名、置信标记和映射依据。参考已有 OpenHachimi 类名；新增类使用描述性命名，并在表中标为 new。
- native/：IDA Pro 9.4 + Hex-Rays 导出的 DLL 函数伪 C；233/233 个函数成功，含合并文件、单函数文件和 JSON 报告。
- provenance/mapping/：复现字节码重映射所需的 TSV 和说明 CSV。
- provenance/payload-meta/MANIFEST.MF：payload 原始 manifest。

## 重命名说明

模块名依据 1.21.11 类构造器中的实际显示名匹配参考项目。例如 RateHelper 按 KillAura 映射为 KillauraModule，FieldHelper 按 Velocity 映射为 VelocityModule。工具类根据当前版本的方法与字段职责对照参考实现；没有直接对应项的 15 个新类标为 new。内部类按外层类一并重命名。

本次重新映射修正了旧表中的功能错配：ScanHelper 对应 RotationUtil2，TokenHelper 对应 RaytraceUtil2，RenderHelper 对应 NativeStringUtil，SignalHelper 对应 2D RenderUtil，ResourceHelper 对应通知工具 Notifications。

## 处理记录

最终 class 字节来自 Minecraft 1.21.11 NeoForge JVM 中已加载类的 Instrumentation retransformation；255 个目标类全部成功。字符串 transformer 将 1,439 处 XOR 0x42 解码调用内联为明文；反编译源码中所有已确认无引用的 XOR 字节数组字段均已清理，当前扫描为 0。

主体源码由 CFR 0.152 导出；FontManager.java 使用 Vineflower 输出修复 CFR 生成的语法错误。资源来自运行中 Hachimi payload 的资源映射，并合并到 dump。字体资源路径已规范为 Minecraft 接受的小写路径。 本地 native DLL 使用 IDA Pro 9.4 + Hex-Rays 分析，导出了 233 个函数的伪 C；详细说明和限制见 native/README.md。

## IntelliJ IDEA

使用 Gradle 导入本目录，目标 JDK 为 21，NeoForge 为 21.11.48。首次 Gradle 同步需要联网下载开发依赖。

这是运行时注入 payload 的反编译分析工程。neoforge.mods.toml 让 ModDevGradle 将 sourceSet 识别为有效 mod 文件；HachimiNeoForgeEntrypoint 在 FMLClientSetupEvent 中初始化字体、模块、配置和事件。为分析工程提供的入口不调用 EventDispatcherImpl.init()，因此跳过其 AntiDebug/异常处理器注册；模块初始化仍会加载现有配置。

已在 JDK 21 与 NeoForge 21.11.48 配置下运行标准 Gradle compileJava，编译通过。修复涉及 CFR 丢失的局部变量/泛型、枚举结构、包裹事件回调和数个未初始化字段；恢复的默认空值经字节码确认未被赋值。此结果验证源码编译，不代表已做游戏内运行测试。

## 相关文档

- [评-OpenHachimi-1.21.11.md](笑点解析-OpenHachimi-1.21.11.md)：完整评价，含 dll 侧 JNI 绑定链、TOFU 自校验、`XOR 0x42` 常量还原。
- [native/README.md](native/README.md)：IDA 导出说明与限制。

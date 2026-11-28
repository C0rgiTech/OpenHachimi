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

注意本项目原本的圆角锯齿多到可以砍树，在[无损音频 5.5](https://www.anthropic.com/claude-opus-5-5) 对其进行2分钟的修改后修复了他的锯齿。

## 让人笑爆睾丸的[反调试](https://zh.wikipedia.org/wiki/%E8%B0%83%E8%AF%95%E5%99%A8)

`security` 包五个文件六百七十六行，看起来很有排面，很有那种会在群里发"我们做了三层防护"再配一张 draw.io 架构图、还带阴影的气质。

核心逻辑：

```java
List<String> args = ManagementFactory.getRuntimeMXBean().getInputArguments();
for (String a : args) {
    if (!(s = a.toLowerCase()).contains("-javaagent") && !s.contains("-agentpath") && !s.contains("jdwp")) continue;
    AntiDebug.trip("jvm-arg");
    return;
}
```

**它他妈只检测你的命令行里有没有 `-javaagent`。**

第一反应是笑，第二反应还是笑，第三反应笑到阴茎痉挛，第四反应笑不出来因为这是真的，第五反应是想骂人但已经不知道从哪骂起。

而这个项目整个就是**靠 `-javaagent` 和 `retransformation` 把那两百五十五个 class 从 JVM 里抠出来的**（`provenance/mapping/` 那张表就是这么来的）。它自己就是 `-javaagent` 的产物，然后它恨 `-javaagent`。这不是反调试，是青春期的自我厌恶，是靠卖淫攒够钱之后开始骂婊子。

`IntegrityCheck.check()` 这个 public static 方法，全项目**零个调用点**。`guardScore()` 也没有调用者。`AntiDebug.TOOL_THREADS` 定义了 `"attach listener"`、`"arthas"`、`"jdwp"`、`"signal dispatcher"`、`"reference handler"` 五个字符串，声明的第一百四十九行之后**从未被读取一次**；`checkThreads()` 里硬编码的是另一份，只有 `"arthas"`，还小写了。这个字段是纯装饰品——一个人在家里摆了一整套手术器械从不用，只为朋友来了能说"我是学医的"，朋友问"能帮我看看这块肉吗"，他说"我不会，我只是喜欢器械"。

`IntegrityCheck.isLoaded()` 有个精彩结构：

```java
try {
    Class<?> c = Class.forName(name, false, ctx);
    if (c == null) return false;
    return true;
} catch (ClassNotFoundException e) {}
finally {
    return false;
}
```

**`finally` 块里 `return false`。** 不管 try 返回什么，最后都 `return false`。一台永远回答"没有"的测谎仪，一棵结不出果的树，一个永远不射的男人——努力了，动了，出汗了，脸红脖子粗，什么都没有，最后还问你"到了吗"。

`ExceptionHandler.install()` 则把 `setDefaultUncaughtExceptionHandler` 设成**完全空的实现**，从此任何线程的任何异常连一行栈都不打印。他管这叫 ExceptionHandler，笔者管这叫把烟雾报警器拆了、灭火器扔了、消防通道焊死，然后在门口挂牌"本宅无火灾隐患"。外加二十一个空 `catch {}`，错误处理哲学可以概括为：**让一切静悄悄地烂掉。** 你搭路卡墙里、打死队友、被服务器封号、游戏崩到 `hs_err` 满硬盘，它都不说话——像个在亲密关系里永远说"我没事"的伴侣，然后某天早上留张纸条走了，纸条上写着"我没事"。

## Native 层：四十九 KB 的 C 代码，一次都没执行过

这一节是新东西，因为笔者上一版说"dll 里 `guard` 出现零次"，那是错的。做 PE 字符串扫描时 `guard` / `integrity` / `hash64` 全部零命中，笔者当时判定为"函数不存在"。手工清理 IDA 反编译之后才明白：**这些名字在原版里是加密存的，首次使用时才解密。** 所以静态扫不出来。这一点作者做得对，笔者认账。

但认完账之后，请看这四十九 KB 的命运。

**先说公道话：Native 层是真代码。** `fnv1a64` 是标准[FNV](https://en.wikipedia.org/wiki/Fowler%E2%80%93Noll%E2%80%93Vo_hash_function)-1a 64；[SHA-256](https://zh.wikipedia.org/wiki/SHA-2) 是 SSE2 向量化实现，K 表 `428A2F98…C67178F2` 和 IV `6A09E667…5BE0CD19` 都对得上标准值；`debugScore()` 直读[PEB](https://zh.wikipedia.org/wiki/%E8%BF%9B%E7%A8%8B%E7%8E%AF%E5%A2%83%E5%9D%97)（`BeingDebugged`、`NtGlobalFlag & 0x70`、`FlsCallback`）、读 DR0–DR3 硬件断点、走 `VirtualQuery` 逐节检查可执行段的页面权限；`imageCodeHash()` 对模块内存做 FNV 异或汇总，最多 256 个区。这是全项目唯一有工程含量的东西，比那八百四十八行方块计数器高到不知哪里去。

然后是它的分数设计：

```
IsDebuggerPresent                      +10
CheckRemoteDebuggerPresent             +10
PEB BeingDebugged / NtGlobalFlag 0x70  +15
DR0-DR3 任一非零                        +20
rdtsc: 1000 次加法 > 50,000,000 ticks   +5
父进程名在 18 个工具黑名单里              +25
当前进程线程数 > 200                    +5
本 DLL 可执行节当前可写                  +30
PEB FlsCallback 非空                    +10
```

满分一百三十，`selfCheck()` 的阈值是 **39**。

先看这分数给谁准备的：`> 200 线程 +5`——加了 mod 的 Minecraft 轻松过两百个线程，白送。`FlsCallback 非空 +10`——正经软件也经常非空，白送。这十五分是送给正常玩家的。而 `codeSectionWritable +30`（下软件断点用 `WriteProcessMemory` 会留下 `PAGE_EXECUTE_READWRITE`）加 `父进程黑名单 +25`，两条凑够五十五，直接越过 39。

再看那个黑名单：`x64dbg.exe`、`idaq64.exe`、`windbg.exe`、[Cheat Engine](https://zh.wikipedia.org/wiki/Cheat_Engine) 的 `cheatengine-x86_64.exe`、`frida-server.exe`……十八个写死的文件名，**全名精确比对，只查父进程**。把 `x64dbg.exe` 改名成 `a.exe`，过。从 `.bat` 启动，父进程是 `cmd.exe`，过。用 `Process32FirstW` 拿父进程名，而不是查 `BeingDebugged`……算了，他查了。

`selfCheck()` 是最精彩的：

```c
static jboolean selfCheck(JNIEnv *env, jclass cls)
{
    if (debugScore() > 39) return JNI_FALSE;
    UINT64 h = imageCodeHash();
    if (!h) return JNI_FALSE;
    if (!g_baselineHash) { g_baselineHash = h; return JNI_TRUE; }   /* 第一次就把当前 hash 当基线 */
    return h == g_baselineHash;
}
```

**这是一个[TOFU](https://en.wikipedia.org/wiki/Trust_on_first_use)（首次使用即信任）校验。** 第一次调用时它把当前内存 hash 记为"正确答案"。也就是说，在它第一次被调用之前打补丁，**补丁后的字节就成了基线**。自己给自己签发的护照，还盖了钢印。真正有效的自校验必须在编译期把 hash 烧进产物，或者从只读数据段里取——他选了"随便你改，改完我记住"。

而 `imageCodeHash()` 遍历的是本模块的 `AllocationBase` 和 `MEM_COMMIT` 区，`Protect & 0x70`。在模块外面另开 RWX 内存放 trampoline、或者用硬件断点、或者干脆 hook `imageCodeHash` 让它返回常量，全部通过。

但这些都是小问题。真正的问题是——**这套东西从头到尾没他妈被调用过一次。**

看绑定链。[JNI](https://zh.wikipedia.org/wiki/Java%E6%9C%AC%E5%9C%B0%E6%8E%A5%E5%8F%A3) 的 `JNI_OnLoad`（`0x272DA39E0`）先找 `hachimi/NativeCore`，失败则退到 `net/minecraftforge/common/internal/util/ClassHelper`。而 Java 侧真正调 `System.load` 之后的持有类是 **`dev.openhachimi.security.NativeLoader`**。两个都找不到，`FindClass` 失败，一个都没注册。

就算注册成功了，名字也对不上：

| dll 里注册的名字 | Java 侧声明的名字 |
|---|---|
| `hash64` `([BJ)J` | `nHash64` —— 多了个 `n` |
| `guardCheck` `()I` | `nGuardCheck` —— 多了个 `n` |
| `nDecode` `([B)Ljava/lang/String;` | `d` —— `NativeStringUtil` 里叫 `d` |
| `nEncode` `(Ljava/lang/String;)[B` | `e` —— 叫 `e` |
| `selfCheck` `()Z` | 无 —— `IntegrityCheck` 里根本没有 native 方法 |
| `registerOverlay` | `nRegisterOverlay` —— 又多了个 `n` |

`RegisterNatives` 唯一能成功的路径是名字和签名**逐字符**匹配。上表没有一行匹配。而每一次 `RegisterNatives` 后面都跟一句：

```c
(*env)->ExceptionClear(env);
```

失败了，把异常咽下去，不留痕迹。

Java 侧也是同一个套路——每个 native 调用外面都包着 `catch (Throwable) {}`。于是 `UnsatisfiedLinkError` 一层一层被吞掉，`NativeLoader.loadError` 被设成一个字符串，然后没有任何人看它（唯一看它的是 `OBSBypassModule` 打印一句提示）。

**结果：四十九 KB 的 SSE2 SHA-256、PEB 直读、DR 寄存器检测、节权限遍历、TOFU 自校验，从落地那天起，一次都没跑过。一个函数都没跑过。一颗子弹都没上膛。**

而它旁边那个 `wipe()`——把刚被 `XOR 0x42` 过的堆缓冲区清零再 `HeapFree`——是全项目最无用的安全措施：一个被全世界知道密钥是 `B` 的字符串，被认真地擦干净了。

最伤的是连带伤害：**OBS 覆盖层是真的能用。** 分层窗口（`UpdateLayeredWindow` + `CreateDIBSection` + `CreateCompatibleDC` + `SetThreadDpiAwarenessContext`）加进程快照找 OBS，这是一套完整可用的实现，它能在 OBS 抓屏里把外挂画面整个抹掉。而它的 native 绑定同样断了——导出表里是 `Java_hachimi_client_obs_NativeOverlay_*` 和 `Java_net_minecraftforge_common_internal_util_EnvironmentHelper_*`，Java 类却叫 `dev.openhachimi.security.NativeOverlayBridge`，mangled name 对不上；走 `RegisterNatives` 又要靠那个找不到类的 `JNI_OnLoad`。所以 `AVAILABLE = false`，`why = "native_not_loaded:..."`。

**全项目唯一值得看的东西，跟着那层假铠甲一起殉葬了。这是本年度最符合"阴茎装好了但没接血管"这个比喻的技术事故。**

## [混淆](https://zh.wikipedia.org/wiki/%E4%BB%A3%E7%A0%81%E6%B7%B7%E6%B7%86)

`NativeStringUtil.e()`：每个字节 `^ 0x42`。密钥是 ASCII 里的 `B`。强度相当于把家门锁上，然后把钥匙插在锁孔里，系一根绳，绳头绑在门把手，旁边贴张纸条写着"钥匙在锁孔里"，然后把纸条压在石头下面，石头上也写着"纸条在石头下面"。

同一个八十四行的类里还住着 [AES-GCM](https://zh.wikipedia.org/wiki/%E9%AB%98%E7%BA%A7%E5%8A%A0%E5%AF%86%E6%A0%87%E5%87%86) 的 `encryptToBase64` / `decryptFromBase64`——SHA-256 派生 AES/GCM/NoPadding、十二字节随机 IV，教科书级的现代加密。父亲是异或 `0x42`，儿子是 AES-GCM，中间隔了七个人类文明史，而且父亲还在给儿子讲"当年我怎么保护你的"。

`NativeOverlayBridge` 里那四个 `S_5EBBE341` 之类的字段，作者做过一轮名称混淆，八位十六进制，非常有排面，非常像会在年会上放 PPT 的人（第一页"安全架构升级"，第二页这些名字，第三页没了，因为只有两页）。里面装的还是 `XOR 0x42`：

```
44 35 54 43 52 39 29 44 45 54 29 46 45 35 38 39 38 120
  ^0x42 -> n  a  t  i  v  e  _  n  o  t  _  l  o  a  d  e  d  :
32 43 44 38 29 36 35 43 46 39 38 120        ->  "bind_failed:"
53 38 35 29 55 44 49 55 50 50 45 48 54 39 38 ->  "wda_unsupported"
50 48 45 32 39 29 36 35 43 46 39 38 120      ->  "probe_failed:"
```

四个全解得出来。而且第一个常量本身就是 `"native_not_loaded:"`——**连报错信息都在提示"native 没加载"**，只不过它被一个空的 `catch` 接住了。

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

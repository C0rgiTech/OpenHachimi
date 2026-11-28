# 评 OpenHachimi 1.21.11，一个把 255 个类改名成 Forge 内部包、然后把搭路点到列表外面去的缝合发射台

**您要是不会写外挂就别他妈写了。**

在[溜溜梅](https://zh.wikipedia.org/wiki/%E5%A4%A7%E5%9E%8B%E8%AF%AD%E8%A8%80%E6%A8%A1%E5%9E%8B)大爆炸的时代，一个圆角都他妈能砍树。

别人家的 Agent 三分钟能给你撸完一个渲染管线，您这儿三分钟的全部产出是：在 `RenderContext.java` 里修一个圆角抗锯齿。而且修之前先搜了四个文件、跑了三条命令、读了 `WatermarkModule`、`RenderUtil`、`WorldRenderUtil`、`RenderContext`，加载 Recaf 验了七次 MC 1.21.11 的 API 签名，最后终于得出结论——"rounded shapes look jagged because `RenderContext.row` fills one strip per GUI pixel row, so at GUI scale 2–3 there is no vertical anti-aliasing"。

说得对，说得太对了。**一个圆角为什么有锯齿，这个价值三分钟的洞察。** 屏幕底下还留着一行 `Editing RenderContext.java 3m 2s`，像个刚学会用改锥的人举着改锥满屋子给人看。

写的还不如[无损音频 5.5](https://www.anthropic.com/claude-opus-5-5)写的。

你在[合成天下](https://www.minecraft.net/)[布吉岛](https://zh.wikipedia.org/wiki/%E6%88%91%E7%9A%84%E4%B8%96%E7%95%8C%E6%9C%8D%E5%8A%A1%E5%99%A8)里打开这个客户端，点搭路没反应，点杀戮光环没反应，点防击退没反应，点自动蜘蛛网还是没反应。你以为是自己配错了，去翻文档、去问群、去重装 Java、去把 `%APPDATA%\.minecraft` 删了重建。那么很有可能是这个死老冯东西从第一天起就没打算让这些模块跑起来——它把五十个模块写完了，然后在注册表里只填了三十五个。

笔者 1.20.1 时代 dump 过它一次，扔在 `D:\project\OpenHachimi` idea ready，当时结论是"能跑，但别问它为什么能跑"。现在它搬到 1.21.11 NeoForge，笔者又 dump 了一遍，结论升级为：**它不但依然不知道为什么能跑，而且作者花了真金白银给自己打了一套反 dump 铠甲，然后第一颗铆钉装反了，第二颗钉在了自己的睾丸上。**

因为作者的老母->张馨芳 死了，所以他决定用两百五十五个 `net.minecraftforge.common.internal.util.XxxHelper` 把自己包起来。这个思路相当于一个人为了证明自己没得梅毒，把生殖器上的溃烂处贴上"科室：皮肤科"的标签，然后继续接客，还在门口挂一块牌子写着"本店已消毒"。

屎就是屎，跟你用不用[溜溜梅](https://zh.wikipedia.org/wiki/%E5%A4%A7%E5%9E%8B%E8%AF%AD%E8%A8%80%E6%A8%A1%E5%9E%8B)没有一鸡巴毛关系，跟你睡觉的时候它在后台迭代了三十四轮更没有关系。是你亲手从裤裆里掏出来放在 GitHub 上，还写了一篇 README。

---

## 初见端倪

一百二十四个 Java 文件，两万八千四百六十六行。这个数字不算什么，HMCL 半条腿都比这长。令人蒙古的是它他妈的构成：

| 项目 | 数量 |
|---|---|
| 被重命名进 `net.minecraftforge.common.internal.util` 的 class | **255 个，全在这一个包里** |
| 模块类总数 / 真正被 `new` 出来 / 从来没被实例化 | 50 / **35** / **15** |
| `@EventHandler` 注解实际使用次数 | **0** |
| 空方法体 `{}` / 空 `catch {}` | 52 / 21 |
| `Minecraft.getInstance()` 写在字段初始化里 | 166 次 / 64 个文件 |
| `getDeclaredField/Method` / `setAccessible(true)` | 41 / 39 |
| `public static` 非 final 字段 | 87 |
| `javac` 编译错误（README 自述） | 186 |

一个外挂的二百五十五个类里不可能有二百五十五个工具类，这他妈是把整个仓库当垃圾桶倒进一个包里，就像一个人在简历上写自己精通二十六门语言、同时在床上保证让对方三十次高潮——你不需要面试他，你也不需要上床，你看他掏口袋的顺序就知道他撒过多少次谎。

这个包名只有一个用途：让在[JVM](https://zh.wikipedia.org/wiki/Java%E8%99%9A%E6%8B%9F%E6%9C%BA)里 `strings` 的分析者扫过去，以为那是 Forge 内部实现然后跳过。思路没毛病，NeoForge 确实有一堆 `internal` 包。问题是他只改了名字，忘了把嘴闭上，另一半在 dll 那一节等着他，烂到让人想起那种把内裤穿在裤子外面、然后声称自己在执行秘密任务的人。

## 雷霆拉屎机

`render/BlockCounterDisplay.java`，**八百四十八行。！**

干什么的？画一个方块计数器。搭路时右下角显示"剩余六十四"的那个小方块。就他妈一个数字。它给自己配了**二十一个动画数组**：

```java
private final float[] opacitySpring     = new float[]{0.0f, 0.0f};
private final float[] widthSpring       = new float[]{28.0f, 0.0f};
private final float[] ySpring           = new float[]{0.0f, 0.0f};
private final float[] iconSpring        = new float[]{0.0f, 0.0f};
private final float[] countSpring       = new float[]{0.0f, 0.0f};
private final float[] trackSpring       = new float[]{0.0f, 0.0f};
private final float[] fillSpring        = new float[]{0.0f, 0.0f};
private final float[] urgencySpring     = new float[]{0.0f, 0.0f};
private final float[] slotSpring        = new float[]{0.0f, 0.0f};
private final float[] layoutWidthSpring = new float[]{28.0f, 0.0f};
private final float[] cellsSpring       = new float[]{1.0f, 0.0f};
private final float[] digitPosition       = new float[6];
private final float[] digitVelocity       = new float[6];
private final float[] digitTarget         = new float[6];
private final float[] digitPending        = new float[6];
private final long[]  digitReleaseAt      = new long[6];
private final float[] digitFlash          = new float[6];
private final float[] digitPop            = new float[6];
private final float[] digitPopVelocity    = new float[6];
private final float[] digitAlpha          = new float[6];
private final float[] digitAlphaVelocity  = new float[6];
```

二十一个。为了画一个他妈的字。其中十个是六位数字每一位的独立动画状态——位置、速度、目标、待定、释放时间戳、闪烁、弹出、弹出速度、透明度、透明度速度。"六十四"变"六十三"，个位那个四要连动十一个状态变量。这不是做动画，这是脑死亡。这是给一个方块计数器办了场婚礼，请十一个伴郎轮流上，新娘是数字 4。

而全部这些在同一帧的渲染线程上积分，外加 `deltaPulses` 每帧遍历、每帧 `remove`。你在[布吉岛](https://zh.wikipedia.org/wiki/%E6%88%91%E7%9A%84%E4%B8%96%E7%95%8C%E6%9C%8D%E5%8A%A1%E5%99%A8)里搭路，下面一个拿钻石剑的人正在砍你，作者关心的是那个 4 有没有优雅地颤一下。**他的优先级排序是：数字的观感 > 你能不能活。** 这个排序放在别处叫性癖，放在这里叫杀人。

同一套东西在别处升级版上演：

| 文件 | 行数 | 实际干的事 |
|---|---|---|
| `AutowebModule.java` | 1,703 | 往脚下放蜘蛛网（死类） |
| `ClickGUIRenderHelper.java` | 1,477 | 给点击界面画圆角 |
| `BlockCounterDisplay.java` | 848 | 画一个 64→63 |
| `ScaffoldModule.java` | 749 | 搭路（死类） |
| `CommandManager.java` | 710 | 解析 `.bind` |

`Autoweb` 塞了八个内部类型、两套并行状态机、`AngleVector` 和 `PredictionTick` 做轨迹预测——为了往脚下放一块蜘蛛网，而且从来没被实例化。`ClickGUIRenderHelper` 靠 `static` 字段记"上一次编辑的是哪个输入框"，还有三个方法互相调，把一个输入框写成薛定谔的输入框：你不点开不知道它开没开，点开了你还是不知道，输入完按回车它可能记了也可能没记，就像那种在床上永远不告诉你到底有没有到的男人。

而 `ClickGUIRenderHelper` 这一千四百七十七行的核心业务是**画圆角**。开头那张截图里，作者（或者他的 Agent）花了三分钟、读了四个文件、跑了三条命令、加载 Recaf 验了七次 API 签名，最后在 `RenderContext.java` 里跟一个圆角的锯齿搏斗，得出"`RenderContext.row` 按 GUI 像素行填条，所以在 GUI scale 2–3 时没有垂直抗锯齿"这个价值三分钟的洞察。

一千四百七十七行的圆角库，产出的圆角还是有锯齿，还得让 Agent 现场回填。这就是"一个圆角都能砍树"的完整含义：**不是圆角难，是他把圆角做成了一个需要一千四百七十七行、需要验证七次 API、需要三分钟诊断、最后还是锯齿的东西。** 一棵树，一把斧头，砍了三个月，树还在。

画水印 815 行 + 画计数器 848 行，加起来比整个 `event` 包（788 行）还长。这是溜溜梅生成代码的指纹：**它不知道什么该长什么该短，因为长短对它没有成本感。** 你说"画个计数器"，它把弹簧、缓动、滚动、闪烁、弹出、透明度、紧急度、槽位全做一遍，因为它见过这些名词。它不知道你只想知道还剩几个方块，就像它不知道你在床上只想要三分钟，它会给你写一份二十页《亲密行为体验优化方案》，然后问你"要不要我同步到 Notion，做成数据库，带 tag、带状态流转、带提醒"。

## 你他妈管这叫事件系统

三层夹心，每层用一种不同的、互相不知道对方存在的方式工作——就像三个人轮流上同一个女人，三人都以为只有自己在场，而且用的是三个不同的洞。

**第一层**：`EventRegistrar.register()` 手工调 `NeoForge.EVENT_BUS.addListener`，二十处，全是匿名 `Consumer<T>` 内部类：

```java
NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientTickEvent.Pre.class, (Consumer)new Consumer<ClientTickEvent.Pre>(){

    @Override
    public void accept(ClientTickEvent.Pre event) {
        handler.onTick(event);
    }
});
```

二十个一模一样的五层嵌套括号，所以反编译产物里躺着 `EventRegistrar$1` 到 `$21`。用 lambda 一行的事，他写六行，多收二十一个 class 文件、二十五 KB 的 jar 体积。二〇二六年，这是行为艺术，需要提前一个月预约展厅。

**第二层**：`ModuleEventBus` 十四张 `CopyOnWriteArrayList`，全 `public static final`，谁都能往里塞，全项目九十处 `subscribeXxx` 散在四十二个文件里。十四个没有门、没有锁、没有隔板的公共厕所，进去的人都不冲。

**第三层**：`ModuleManager` 二十来个静态 `onXxx()`，手工遍历上面十四张表之一，`if (!e.owner.enabled) continue;`，然后 `safeInvoke`。

然后来了：

```java
public static void onPreTick() {
    RotationManager.beginTick();
    for (ModuleEventBus.Entry<TickHandler> e : ModuleEventBus.PRE_TICK) {
        if (!(e.owner instanceof NoslowModule) || !e.owner.enabled) continue;
        ModuleManager.safeInvoke(e.owner, () -> ((TickHandler)e.handler).onEvent());
    }
    for (ModuleEventBus.Entry<TickHandler> e : ModuleEventBus.PRE_TICK) {
        if (e.owner instanceof NoslowModule || !e.owner.enabled) continue;
        ModuleManager.safeInvoke(e.owner, () -> ((TickHandler)e.handler).onEvent());
    }
    RotationManager.afterModules();
}
```

**同一个列表，遍历了两遍。？？？**

这他妈是什么写法。

一遍只跑 `NoslowModule`，一遍跳过它跑其他所有，就为让 NoSlow 第一个跑。`onUseItem()` 里也是这两遍，一字不差。给订阅加个 `priority` 字段排序，这个解法二〇〇九年 C# 里就写完了，写完还能剩二十分钟喝咖啡。他的解法是遍历两次，然后在条件里 `instanceof` 一个具体模块名，出现四次；`instanceof ChatoverlayModule` 三次。**一个号称通用的事件总线，硬编码了具体模块的类名。** 相当于造了一台通用车床，然后在旁边贴张纸写着"加工这个零件时请人工把主轴掰弯"。

收益是什么？`NoslowModule` 早跑零点几毫秒。人眨一次眼的百分之一。你在布吉岛被一刀砍死之前的那一点时间。

然后请准备好：**`NoslowModule` 从来没有被实例化过。** 它不在 `init()` 那三十五个 `new` 里。作者写了两个循环、四行 `instanceof`、一个 `continue`，专门为一台根本不在场的机器让路，每 tick 判断两次，然后对着空气温柔地说"您先请"。这他妈比给不存在的情人留着副驾驶座还深情，而且每 tick 留、一秒钟留二十次、二十年如一日。

更蒙古的是 `event/EventHandler.java`，十九行，定义了带 `priority()` 和 `receiveCancelled()` 的注解，`@Retention(SOURCE)`，非常专业非常 Forge——**全项目零处使用。** 写完了，零处使用。这他妈叫什么事儿？这叫给自己办葬礼，然后躺在棺材里等客人。一具尸体，穿着西装戴着礼帽喷了古龙水，站在门口迎客，客人从后门进、从后门出，连他擦过的皮鞋都没看一眼。

## Java 层那个[反调试](https://zh.wikipedia.org/wiki/%E8%B0%83%E8%AF%95%E5%99%A8)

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

## dll 自己把自己卖了

导出表：

```
Java_net_minecraftforge_common_internal_util_EnvironmentHelper_attach
...blit / create / destroy / hide / isExcluded / supported
Java_hachimi_client_obs_NativeOverlay_attach
...blit / create / destroy / hide / isExcluded / supported
HachimiBindCore
registerOverlay
JNI_OnLoad
```

假名 `EnvironmentHelper` 和真名 `hachimi/client/obs/NativeOverlay` 肩并肩躺在 `.rdata` 里，中间还夹着 `hachimi.dll` 这个自己的文件名。他妈的一对狗男女就这么并肩躺着，一个戴着面具，一个没戴。

他辛辛苦苦把两百五十五个类改名成 Forge 内部包，指望分析者以为那是 Forge 代码；然后编译 dll 时忘了 `-fvisibility=hidden`，或者根本没写 `.def`，把真名假名一起导出了。

这个信息保护水平相当于一个人戴假发、贴假胡子、换身份证、改微信名、用三层 VPN、办十张电话卡，然后 T 恤正面印着真名，背面印着住址，领口挂着工牌，工牌上有二维码，扫一下是他妈的他的微博，微博置顶还是"我在做 Minecraft 外挂"。

导入表里的 `IsDebuggerPresent` 和 `CheckRemoteDebuggerPresent` 是 Windows 逆向教程第一课的作业。二〇二六年还用它们，感觉像给装了人脸识别的保险库配了把铜挂锁，挂锁还挂在隔壁门上，隔壁还没人住，还贴着"出租"。

## 五十个模块，三十五个被实例化，十五个是尸体

`ModuleManager.init()`：七个 `addEnabled` + 二十八个 `modules.add`，共三十五。

而 `modules/` 目录里有**五十个**模块类。另外十五个，全项目搜不到一处 `new`：

```
AutopearlModule    ← 自动末影珍珠      NoslowModule       ← 防减速
AutosoupModule     ← 自动喝汤          ScaffoldModule     ← 搭路
AutowebModule      ← 自动蜘蛛网        VelocityModule     ← 防击退
CriticalsModule    ← 跳跃暴击          KillauraModule     ← 杀戮光环
CrystalauraModule  ← 水晶光环          MidpearlModule     ← 中距离末影珍珠
FastwebModule      ← 快速蜘蛛网        S08detectorModule  ← S08 检测
FpsboostModule     ← 帧数提升          InventoryrenderModule ← 物品栏渲染
KeepsprintModule   ← 保持疾跑
```

**搭路、杀戮光环、防击退、自动喝汤、自动末影珍珠、自动蜘蛛网、跳跃暴击、防减速、水晶光环。**

这不是边缘功能，这是[合成天下](https://www.minecraft.net/)[布吉岛](https://zh.wikipedia.org/wiki/%E6%88%91%E7%9A%84%E4%B8%96%E7%95%8C%E6%9C%8D%E5%8A%A1%E5%99%A8)外挂的**全部核心**。PVP 客户端之所以叫 PVP 客户端就是因为有这几样；去掉它们，剩下一个自瞄加一个连点器加一堆 HUD——有用，但不举；能发力，但使不上劲；看起来很凶，一碰就散。

它们写得很认真。`ScaffoldModule` 七百四十九行，`telly` / `snap` / `safeWalk` / `rotateSpeed` / `rotateBackSpeed` / `tellyTick` / `autoStuck` / `stuckMode` 一堆设置，反射抓 `f_105210_` 再退回 `isDestroying` 的双重 try-catch，九个静态瞄准变量，自己一套 `PlayerMotionSimulator`。`AutowebModule` 一千七百零三行。`VelocityModule` 有包队列、`FakeLag` 联动、包类型白名单。

然后它们从来没被加载。`INSTANCE` 永远是 `null`：

```java
AutosoupModule self = ModuleManager.getModule(AutosoupModule.class);
return self != null && self.enabled && ...      // 永远 false
```

`CriticalsModule` 里 `KillauraModule.INSTANCE` 和 `VelocityModule.INSTANCE` 永远 `null`——而且它自己也是死的，所以连 NPE 都抛不出来。两个死人互相致敬，本年度最佳同性爱情。

而那个双循环，为 `NoslowModule` 留的副驾驶座，永远空着。

**这不是代码，这是守灵。** 每天给不存在的亲人摆一副碗筷，把死者的名字念三千遍，而死者从来没活过，连胎儿都不算，连一次射精都不算。

`S08detectorModule` 更荒诞：二十九行，唯一逻辑是收到 `ClientboundPlayerPositionPacket` 就弹"Detected S08!"。这包在任何正常服务器里每秒到好几次。它连实例化都没有，所以连刷屏都做不到。建了类、写了逻辑、加了 `Misc` 分类，然后忘了加进列表——相当于向全世界宣布征婚，然后把信箱焊死，因为信箱从来就没装。

`Autoweb` 1703 + `Scaffold` 749 + `ClickGUIRenderHelper` 1477 = 3929 行，占全项目 **13.8%**。这 13.8% 里一半是死的，另一半在给那两个死的画圆角。

一个项目 13.8% 的代码在给不该存在的尸体化妆，免费、永久、每帧都在化。没人要求他这么做，他就是想把两个死掉的模块打扮漂亮点，好让它们躺在那儿的时候看起来像是活的。

## 其他一些屎

- **166 处 `Minecraft.getInstance()` 写在字段初始化里，64 个文件。** 从构造那刻起冻结单例引用，实例一重建全部指向僵尸，没有一处检查它还活不活。像公司给每个员工发了前台座位号，前台拆了三年，员工还在往那张椅子送快递，堆到天花板，发件人全是同一个人。
- **两个 `FontManager`。** `config/` 下一个一百行，`utils/render/font/` 下一个四百七十六行，同名不同包，`init()` 里用全限定名分别调两次。那种"我知道名字取得不好，所以每次叫孩子都连姓氏一起叫"的家长，叫完还解释"这样不会搞错"，然后两个孩子都回头了。
- **字体 13.12 MiB，占 `resources` 的 98.9%。** `pingfang.ttf` 10,923,212 字节，苹果苹方，商用授权字体——就像他写反调试时没想过 `Thread.setName()` 是 public 的，写反 dump 时没想过 dll 导出表，写模块时没想过要实例化。花了 13.12 MB 让自己好看，花了零字节让自己能跑：一个人花三万块买整套护肤品，然后住在一个没有自来水的房子里。
- **87 个 `public static` 非 final 字段。** `targetYaw` / `targetPitch` / `hasTargetRotation` 这组三件套在 `Autoweb`、`Autosoup`、`Autopearl`、`Crystalaura` 各有一份，四个模块各维护自己的"当前瞄准角"，互不知道对方存在，大多数没 `volatile`。四个男人共用一张床，都以为只有自己在上面睡，床单还是分别买的、分别洗的、分别叠的。
- **8 个残留 SRG 名**：`f_91078_`、`f_233531_`、`m_105362_`、`f_105210_`、`f_91068_`、`f_90818_`、`f_20954_`、`f_108583_`。`ScaffoldModule` 里先试 `f_105210_` 再试 `isDestroying`——"不知道哪个能用就两个都试"的写法，跟一个男人同时给两个女人发"在吗"然后等谁先回是同一个逻辑，而且这两个女人还都叫小美。
- **默认开着的七个**：`AimAssist`、`AutoClicker`、`JumpReset`、`AutoTools`、`Eagle`、`FastPlace`、`Scoreboardhud`。一个布吉岛外挂默认给用户开自瞄和连点器。作者对用户画像非常清楚，清楚到能说出那个人的年龄、学历、家庭结构、择业方向和未来十年收入曲线。
- **五十个模块四种命名风格**：`KillAura`、`Autoweb`、`Autosoup`、`AutoClicker`、`ESP`、`ChatOverlay`，还有 `Potion HUD` 带空格。五十次独立生成，没有一次生成时作者在场。五十次相亲，每次换衣服换话术换名字，坚信对方不会发现——其实第一天就发现了，只是觉得好玩。
- **[Gradle](https://zh.wikipedia.org/wiki/Gradle) 里 `-Xmx2G` + `workers.max=1` + `daemon=false`**，然后 102,454 字节的 `hs_err_pid40148.log` 躺在根目录：`failed to map 2801795072 bytes. Error detail: G1 virtual space`。给卡车加三轮车的油，抱怨它拉不动，写一份 102KB 尸检报告，留在项目根目录给所有人看，然后继续写反调试。
- **README 自己承认** javac 抛 186 个错误、"当前源码仍不能作为可编译重版本"。连编译都过不了，唯一功能是"给人看"。这一点笔者欣赏——它知道自己不行，写在第一页，不像 `IntegrityCheck` 装作很重要、写了一百六十四行、然后没人管，像个挂着"主治医师"牌子却从来没坐过诊的死人。

## recap

说了这么多，说实话，笔者感到莫名其妙的伤感。

让人难受的不是那 848 行计数器，不是遍历两遍的列表，甚至不是那个检测 `-javaagent` 的反调试。这些都很蠢，但蠢是有趣的，蠢是可以被嘲笑的，蠢是活着的。

是那十五个尸体。`Scaffold` 749、`Autoweb` 1703、`Killaura` 249、`Velocity` 245、`Autosoup` 378、`Autopearl` 559、`Midpearl` 529——四千多行，有状态机、有相位、有反射兜底、有预测模拟、有专门为它准备的 `subscribePreTick`、还有专门给别的模块查的 `hasTargetRotation`。

然后它们在 `init()` 里没有位置。

笔者能想象那个过程：列表一行一行加，每次敲一行 `modules.add(new XxxModule());`，敲到第三十五行，[溜溜梅](https://zh.wikipedia.org/wiki/%E5%A4%A7%E5%9E%8B%E8%AF%AD%E8%A8%80%E6%A8%A1%E5%9E%8B)上下文用完了，或者它觉得"够了"，或者剩下的写进了另一个草稿文件忘了合并。十五个类躺在目录里，字节码完好，注解齐全，`INSTANCE` 永远空着，像十五个退役的士兵站在操场上，每天按时列队，等一个不会来的命令。

这些都是同一个人做的。他真的想过"我要做一个很酷的客户端"，认真到写了六百七十六行去检测 `btrace` 和 `greys` 这两个二〇一五年就没什么人用的工具，认真到写了四十九 KB 的 SSE2 SHA-256，然后忘了在 `init()` 里给搭路留一行。

笔者小学四年级写过一份《我的世界启动器》，VB6 写的，画了十二个按钮，十一个是空的，点下去什么都不发生。我用一个写着"高级功能"的 Label 把它们盖住。后来我同桌点开了，我跟他解释说"这些是预留的"。

我现在明白了，那不是预留，那是我不知道怎么写。

或许他也一样：先把十五个模块写完，写得漂漂亮亮，然后去做更急的事——给字符串异或 `0x42`，给 dll 编一个 `EnvironmentHelper` 的假面具，写一个永远返回 `false` 的测谎仪，写一套从来不会被注册的 JNI 表。这些他都会，这些都很像"安全"，很像"专业"，很像被问起在做什么时能立刻说出口的东西，很像一个人在床上最想证明自己时做的那些动作——用力、复杂、看起来很厉害、全程没有一处真正到点，事后还问你"爽不爽"。

而"把搭路加进列表"不像任何东西。它太简单，简单到不需要才华，只需要在第三十六行再敲一行。

也行吧。至少 dump 得出来，游戏能跑，自瞄能用。那个 OBS 覆盖层是真不错——可惜它的 native 也绑不上，跟着那层假铠甲一起埋了，四十九 KB 的代码躺在 `assets/hachimi/native/hachimi.dll` 里，安静得像一句没被听见的"您先请"。

至于那十五个模块，就让他们站着吧。反正每 tick 第一次遍历都会路过他们的位置，判断一下，然后说"您先请"。

行了各位别浪费 Token 了，洗洗睡吧。

---

*基于 `D:\deobf\hachimi-export\OpenHachimi-1.21.11NeoForge` 静态分析 + `hachimi.dll` 手工清理的 IDA 9.4 / Hex-Rays 伪代码。行数、字段数、模块实例化点均为实测；dll 侧 JNI 绑定链、TOFU 自校验、名字签名不匹配表为逐函数核对结果；`XOR 0x42` 常量已手算还原。上一版"dll 内不存在 guard 相关函数"的判断已更正：这些名字在字符串表中加密存储，静态扫描不可见。项目上游 `C0rgiTech/OpenHachimi`，本文以 CC BY 4.0 授权。*

---

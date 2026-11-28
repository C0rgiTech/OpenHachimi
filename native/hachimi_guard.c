/*
 * hachimi.dll: protection-layer code (for review)
 *
 * Hand-cleaned from IDA 9.4 + Hex-Rays pseudocode; each function is marked with its original address.
 * The Java method names / signatures come from the decrypted RegisterNatives tables (verified).
 * Internal helper names are inferred from their behaviour ("inferred" where marked); the IDA original name is in the comment.
 * In the original, every Java name / signature below is stored encrypted and decrypted on first use (see the string table in README.md).
 *
 * JNI vtable offsets map to: 1336 NewStringUTF, 1352 GetStringUTFChars, 1360 ReleaseStringUTFChars,
 *   1368 GetArrayLength, 1408 NewByteArray, 1472 GetByteArrayElements, 1536 ReleaseByteArrayElements,
 *   1720 RegisterNatives, 136 ExceptionClear, 48 FindClass.
 */
#include <windows.h>
#include <tlhelp32.h>
#include <intrin.h>
#include <jni.h>

/* ============================================================================================== */
/* Basic algorithms                                                                               */
/* ============================================================================================== */

/* 0x272DA1830  FNV-1a 64-bit; seed == 0 uses the standard offset basis */
static UINT64 fnv1a64(const BYTE *p, SIZE_T n, UINT64 seed)
{
    UINT64 h = seed ? seed : 0xCBF29CE484222325ull;
    while (n--)
        h = (h ^ *p++) * 0x100000001B3ull;
    return h;
}

/* 0x272DA1880 compression function + 0x272DA1D10 padding/finalisation: standard SHA-256
 * K table (0x272DAA000: 428A2F98 ... C67178F2) and IV (0x272DAA100: 6A09E667 ... 5BE0CD19) checked against the standard values.
 * The original is an SSE2-vectorised implementation; omitted here, standard SHA-256 semantics apply. Output is a 32-byte big-endian digest. */
static void sha256(const BYTE *data, SIZE_T len, BYTE out[32]);

/* 0x272DA17F0  byte-by-byte zeroing (pseudo SecureZeroMemory: clears the plaintext buffer before freeing it) */
static void wipe(BYTE *p, SIZE_T n) { while (n--) *p++ = 0; }

/* ============================================================================================== */
/* Anti-debug scoring: guardCheck ()I                                                             */
/* ============================================================================================== */

/* 0x272DA2150  hardware breakpoints: any of DR0-DR3 non-zero */
static BOOL hasHwBreakpoints(void)
{
    CONTEXT ctx = {0};
    ctx.ContextFlags = CONTEXT_DEBUG_REGISTERS;            /* 0x100010 */
    if (!GetThreadContext(GetCurrentThread(), &ctx))
        return FALSE;
    return (ctx.Dr0 | ctx.Dr1 | ctx.Dr2 | ctx.Dr3) != 0;
}

/* 0x272DA9000: 18 wide-string pointers */
static const wchar_t *const kToolBlacklist[18] = {
    L"x64dbg.exe", L"x32dbg.exe", L"ollydbg.exe", L"idaq.exe", L"idaq64.exe", L"ida.exe",
    L"ida64.exe", L"windbg.exe", L"cdb.exe", L"ntsd.exe", L"dnspy.exe", L"cheatengine-x86_64.exe",
    L"processhacker.exe", L"procmon.exe", L"procmon64.exe", L"api_monitor.exe",
    L"apimonitor-x64.exe", L"frida-server.exe",
};

/* ASCII case-insensitive full match (the original only folds A-Z) */
static BOOL wieq(const wchar_t *a, const wchar_t *b)
{
    for (;; a++, b++) {
        wchar_t x = *a, y = *b;
        if (x >= L'A' && x <= L'Z') x += 32;
        if (y >= L'A' && y <= L'Z') y += 32;
        if (x != y) return FALSE;
        if (!x)     return TRUE;
    }
}

/* 0x272DA2210  whether the parent process name is on the blacklist (two Toolhelp snapshots: find the PPID first, then its name) */
static BOOL parentIsBlacklisted(void)
{
    DWORD pid = GetCurrentProcessId(), ppid = 0;
    PROCESSENTRY32W pe = { sizeof(pe) };

    HANDLE snap = CreateToolhelp32Snapshot(TH32CS_SNAPPROCESS, 0);
    if (snap == INVALID_HANDLE_VALUE) return FALSE;
    if (Process32FirstW(snap, &pe)) {
        do { if (pe.th32ProcessID == pid) { ppid = pe.th32ParentProcessID; break; } }
        while (Process32NextW(snap, &pe));
    }
    CloseHandle(snap);
    if (!ppid) return FALSE;

    BOOL hit = FALSE;
    snap = CreateToolhelp32Snapshot(TH32CS_SNAPPROCESS, 0);
    if (snap == INVALID_HANDLE_VALUE) return FALSE;
    pe.dwSize = sizeof(pe);
    if (Process32FirstW(snap, &pe)) {
        do {
            if (pe.th32ProcessID != ppid) continue;
            for (int i = 0; i < 18 && !hit; i++)
                hit = wieq(pe.szExeFile, kToolBlacklist[i]);
            break;                                         /* only the first entry with a matching PID is checked */
        } while (Process32NextW(snap, &pe));
    }
    CloseHandle(snap);
    return hit;
}

/* 0x272DA2400  more than 200 threads in the current process */
static BOOL tooManyThreads(void)
{
    DWORD pid = GetCurrentProcessId();
    int n = 0;
    HANDLE snap = CreateToolhelp32Snapshot(TH32CS_SNAPTHREAD, 0);
    if (snap == INVALID_HANDLE_VALUE) return FALSE;
    THREADENTRY32 te = { sizeof(te) };
    if (Thread32First(snap, &te)) {
        do n += te.th32OwnerProcessID == pid; while (Thread32Next(snap, &te));
        CloseHandle(snap);
        return n > 200;
    }
    CloseHandle(snap);
    return FALSE;
}

/* 0x272DA24A0  any section of this DLL with IMAGE_SCN_MEM_EXECUTE whose current page protection is writable
 * (Protect & 0xCC = READWRITE | WRITECOPY | EXECUTE_READWRITE | EXECUTE_WRITECOPY): a sign of a software breakpoint or patch */
static BOOL codeSectionWritable(void)
{
    HMODULE self = NULL;
    if (!GetModuleHandleExW(GET_MODULE_HANDLE_EX_FLAG_FROM_ADDRESS | GET_MODULE_HANDLE_EX_FLAG_UNCHANGED_REFCOUNT,
                            (LPCWSTR)codeSectionWritable, &self))   /* the original passes the address of sub_272DA2570 */
        return FALSE;
    IMAGE_DOS_HEADER *dos = (IMAGE_DOS_HEADER *)self;
    if (dos->e_magic != IMAGE_DOS_SIGNATURE) return FALSE;
    IMAGE_NT_HEADERS *nt = (IMAGE_NT_HEADERS *)((BYTE *)self + dos->e_lfanew);
    IMAGE_SECTION_HEADER *s = IMAGE_FIRST_SECTION(nt);
    for (WORD i = 0; i < nt->FileHeader.NumberOfSections; i++, s++) {
        if (!(s->Characteristics & IMAGE_SCN_MEM_EXECUTE)) continue;
        MEMORY_BASIC_INFORMATION mbi = {0};
        if (VirtualQuery((BYTE *)self + s->VirtualAddress, &mbi, sizeof(mbi)) && (mbi.Protect & 0xCC))
            return TRUE;
    }
    return FALSE;
}

/* 0x272DA2570  anti-debug score; guardCheck (sub_272DA2800 = jmp here) returns this value to Java as-is */
static jint debugScore(void)
{
    int score = 0;
    BOOL remote = FALSE;
    PEB *peb = (PEB *)__readgsqword(0x60);

    if (IsDebuggerPresent())                                                   score += 10;
    if (CheckRemoteDebuggerPresent(GetCurrentProcess(), &remote) && remote)    score += 10;
    if (peb && (peb->BeingDebugged /* +0x2 */ ||
                (*(ULONG *)((BYTE *)peb + 0xBC) /* NtGlobalFlag */ & 0x70)))     score += 15;
    if (hasHwBreakpoints())                                                    score += 20;

    UINT64 t0 = __rdtsc();
    volatile UINT64 sink = 0;
    for (UINT64 i = 0; i < 1000; i++) sink += i;
    if (__rdtsc() - t0 > 50000000)                                             score += 5;   /* 0x2FAF080 */

    if (parentIsBlacklisted())                                                 score += 25;
    if (tooManyThreads())                                                      score += 5;
    if (codeSectionWritable())                                                 score += 30;
    if (peb && *(void **)((BYTE *)peb + 0x320) /* FlsCallback */)              score += 10;
    return score;
}

/* 0x272DA2800  guardCheck ()I */
static jint JNICALL guardCheck(JNIEnv *env, jclass cls) { return debugScore(); }

/* ============================================================================================== */
/* Self-check: selfCheck ()Z                                                                      */
/* ============================================================================================== */

/* 0x272DA28A0  hash of this DLL's executable memory: walks the VirtualQuery regions that belong to this module's
 * AllocationBase, keeps those with State == MEM_COMMIT and Protect & 0x70 (EXECUTE | EXECUTE_READ | EXECUTE_READWRITE),
 * takes FNV-1a of each region, and XORs them together; at most 256 regions */
static UINT64 imageCodeHash(void)
{
    HMODULE self = NULL;
    if (!GetModuleHandleExW(GET_MODULE_HANDLE_EX_FLAG_FROM_ADDRESS | GET_MODULE_HANDLE_EX_FLAG_UNCHANGED_REFCOUNT,
                            (LPCWSTR)imageCodeHash, &self))
        return 0;
    UINT64 h = 0xCBF29CE484222325ull;
    int regions = 0;
    MEMORY_BASIC_INFORMATION mbi = {0};
    for (BYTE *p = (BYTE *)self;
         VirtualQuery(p, &mbi, sizeof(mbi)) && regions != 256 && mbi.AllocationBase == self;
         p = (BYTE *)mbi.BaseAddress + mbi.RegionSize) {
        if ((mbi.Protect & 0x70) && mbi.State == MEM_COMMIT) {
            regions++;
            h ^= fnv1a64(p, mbi.RegionSize, 0);
        }
    }
    return h;
}

static UINT64 g_baselineHash;   /* qword_272DAE258 */

/* 0x272DA2D20  selfCheck ()Z : score <= 39, and the code hash equals the value recorded on the first call */
static jboolean JNICALL selfCheck(JNIEnv *env, jclass cls)
{
    if (debugScore() > 39)
        return JNI_FALSE;
    UINT64 h = imageCodeHash();
    if (!h)
        return JNI_FALSE;
    if (!g_baselineHash) {            /* first call: record the baseline and return true */
        g_baselineHash = h;
        return JNI_TRUE;
    }
    return h == g_baselineHash;
}

/* ============================================================================================== */
/* Hashes / encoding                                                                              */
/* ============================================================================================== */

/* 0x272DA2810  hash64 ([BJ)J : FNV-1a 64 of a byte[]; seed == 0 uses the standard offset basis */
static jlong JNICALL hash64(JNIEnv *env, jclass cls, jbyteArray data, jlong seed)
{
    if (!data) return 0;
    jsize n = (*env)->GetArrayLength(env, data);
    jbyte *p = (*env)->GetByteArrayElements(env, data, NULL);
    if (!p) return 0;
    UINT64 h = fnv1a64((BYTE *)p, n, (UINT64)seed);
    (*env)->ReleaseByteArrayElements(env, data, p, JNI_ABORT);
    return (jlong)h;
}

/* 0x272DA2970  nSha256 ([B)[B : returns a 32-byte SHA-256 digest; returns null when the input is null */
static jbyteArray JNICALL nSha256(JNIEnv *env, jclass cls, jbyteArray data)
{
    if (!data) return NULL;
    jsize n = (*env)->GetArrayLength(env, data);
    jbyte *p = (*env)->GetByteArrayElements(env, data, NULL);
    if (!p) return NULL;
    jbyteArray out = (*env)->NewByteArray(env, 32);
    if (out) {
        jbyte *o = (*env)->GetByteArrayElements(env, out, NULL);
        if (o) {
            sha256((BYTE *)p, n, (BYTE *)o);
            (*env)->ReleaseByteArrayElements(env, out, o, 0);
        }
    }
    (*env)->ReleaseByteArrayElements(env, data, p, JNI_ABORT);
    return out;
}

/* 0x272DA2A50  nEncode (Ljava/lang/String;)[B : XOR each byte of the Modified-UTF-8 with 0x42 */
static jbyteArray JNICALL nEncode(JNIEnv *env, jclass cls, jstring s)
{
    if (!s) return (*env)->NewByteArray(env, 0);
    const char *u = (*env)->GetStringUTFChars(env, s, NULL);
    if (!u) return (*env)->NewByteArray(env, 0);
    int n = (int)strlen(u);
    jbyteArray out = (*env)->NewByteArray(env, n);
    if (out && n > 0) {
        jbyte *o = (*env)->GetByteArrayElements(env, out, NULL);
        if (o) {
            for (int i = 0; i < n; i++) o[i] = u[i] ^ 0x42;
            (*env)->ReleaseByteArrayElements(env, out, o, 0);
        }
    }
    (*env)->ReleaseStringUTFChars(env, s, u);
    return out;
}

/* 0x272DA2B90  nDecode ([B)Ljava/lang/String; : inverse of nEncode; returns "" on failure (0x272DAA37A) */
static jstring JNICALL nDecode(JNIEnv *env, jclass cls, jbyteArray data)
{
    if (!data) return (*env)->NewStringUTF(env, "");
    jsize n = (*env)->GetArrayLength(env, data);
    if (n <= 0) return (*env)->NewStringUTF(env, "");
    jbyte *p = (*env)->GetByteArrayElements(env, data, NULL);
    if (!p) return (*env)->NewStringUTF(env, "");

    BYTE *buf = HeapAlloc(GetProcessHeap(), 0, (SIZE_T)n + 1);
    if (!buf) {
        (*env)->ReleaseByteArrayElements(env, data, p, JNI_ABORT);
        return (*env)->NewStringUTF(env, "");
    }
    for (jsize i = 0; i < n; i++) buf[i] = p[i] ^ 0x42;
    buf[n] = 0;
    jstring r = (*env)->NewStringUTF(env, (char *)buf);
    wipe(buf, (SIZE_T)n + 1);
    HeapFree(GetProcessHeap(), 0, buf);
    (*env)->ReleaseByteArrayElements(env, data, p, JNI_ABORT);
    return r;
}

/* ============================================================================================== */
/* Registration entries                                                                           */
/* ============================================================================================== */

/* 0x272DA3300  NativeCore.registerNative(Class) */
static void JNICALL registerNative(JNIEnv *env, jclass self, jclass target)
{
    static const JNINativeMethod m[] = {
        { "hash64",     "([BJ)J", (void *)hash64     },
        { "guardCheck", "()I",    (void *)guardCheck },
    };
    if (!target) return;
    (*env)->RegisterNatives(env, target, m, 2);
    (*env)->ExceptionClear(env);
}

/* 0x272DA2EF0  NativeCore.registerCrypt(Class) */
static void JNICALL registerCrypt(JNIEnv *env, jclass self, jclass target)
{
    static const JNINativeMethod m[] = {
        { "nDecode", "([B)Ljava/lang/String;",  (void *)nDecode },
        { "nEncode", "(Ljava/lang/String;)[B",  (void *)nEncode },
        { "nSha256", "([B)[B",                  (void *)nSha256 },
    };
    if (!target) return;
    (*env)->RegisterNatives(env, target, m, 3);
    (*env)->ExceptionClear(env);
}

/* 0x272DA2D70  NativeCore.registerGuard(Class) */
static void JNICALL registerGuard(JNIEnv *env, jclass self, jclass target)
{
    static const JNINativeMethod m[] = {
        { "selfCheck", "()Z", (void *)selfCheck },
    };
    if (!target) return;
    (*env)->RegisterNatives(env, target, m, 1);
    (*env)->ExceptionClear(env);
}

/*
 * The 4 static methods registered on NativeCore by JNI_OnLoad (0x272DA39E0) and by the export HachimiBindCore(env, cls) (0x272DA35B0):
 *   registerNative (Ljava/lang/Class;)V -> registerNative
 *   registerCrypt  (Ljava/lang/Class;)V -> registerCrypt
 *   registerGuard  (Ljava/lang/Class;)V -> registerGuard
 *   registerOverlay(Ljava/lang/Class;)V -> registerOverlay (see hachimi_overlay.c)
 * JNI_OnLoad first tries "hachimi/NativeCore", then falls back to "net/minecraftforge/common/internal/util/ClassHelper".
 * HachimiBindCore registers on whatever jclass it is passed (it returns immediately if env or cls is null).
 * Design: Java calls NativeCore.registerXxx(SomeClass.class) to attach these natives to any class it chooses, so the Java-side
 * holder class name of the protection methods does not appear in the DLL.
 */

/*
 * hachimi.dll: functional code (OBS overlay window)
 *
 * Hand-cleaned from IDA 9.4 + Hex-Rays pseudocode. Each function is marked with its original address so it can be checked in IDA.
 * Removed: protection-layer code (anti-debug, self-check, string encryption, XOR/hash helpers), the Forge decoy duplicate exports, and the MinGW/libstdc++ runtime.
 * Decrypted strings are written inline as plaintext. See README.md for the list of removed items.
 *
 * Function and field names are either JNI-visible method names (taken from the RegisterNatives tables, verified),
 * or inferred from the Win32 calls (marked "inferred" where they appear).
 */
#include <windows.h>
#include <jni.h>

/* Handle object allocated by create (operator new(0x20)); returned to Java as a jlong */
typedef struct OverlayHandle {
    HWND     hwnd;      /* +0x00 */
    jint     width;     /* +0x08  size last applied in attach */
    jint     height;    /* +0x0C */
    jboolean excluded;  /* +0x10  set to 1 in create and never changed */
    jboolean visible;   /* +0x11  whether currently shown (cleared by attach when it hides the window; hide does not touch it) */
    /* +0x12..0x13 padding */
    jint     x;         /* +0x14  last screen position, initially -1 */
    jint     y;         /* +0x18  initially -1 */
} OverlayHandle;

static BOOL g_classRegistered;          /* byte_272DAE260 */
#define OVERLAY_CLASS L"HachimiObsOverlay"

/* 0x272DA41B0  supported ()Z */
JNIEXPORT jboolean JNICALL
Java_hachimi_client_obs_NativeOverlay_supported(JNIEnv *env, jclass cls)
{
    return JNI_TRUE;
}

/* 0x272DA41C0  create (II)J */
JNIEXPORT jlong JNICALL
Java_hachimi_client_obs_NativeOverlay_create(JNIEnv *env, jclass cls, jint width, jint height)
{
    HINSTANCE hInst = GetModuleHandleW(NULL);

    if (!g_classRegistered) {
        WNDCLASSEXW wc = {0};
        wc.cbSize        = sizeof(wc);
        wc.lpfnWndProc   = DefWindowProcW;
        wc.hInstance     = hInst;
        wc.hCursor       = LoadCursorW(NULL, IDC_ARROW);
        wc.lpszClassName = OVERLAY_CLASS;
        RegisterClassExW(&wc);
        g_classRegistered = TRUE;
    }

    /* 0x080800A8 = NOACTIVATE | LAYERED | TOOLWINDOW | TRANSPARENT | TOPMOST */
    HWND hwnd = CreateWindowExW(
        WS_EX_NOACTIVATE | WS_EX_LAYERED | WS_EX_TOOLWINDOW | WS_EX_TRANSPARENT | WS_EX_TOPMOST,
        OVERLAY_CLASS, L"", WS_POPUP,
        0, 0, width > 0 ? width : 1, height > 0 ? height : 1,
        NULL, NULL, hInst, NULL);
    if (!hwnd)
        return 0;

    OverlayHandle *h = (OverlayHandle *)operator_new(sizeof(OverlayHandle)); /* sub_272DA8510 */
    h->hwnd     = hwnd;
    h->width    = width;
    h->height   = height;
    h->excluded = JNI_TRUE;
    h->visible  = JNI_FALSE;
    h->x = h->y = -1;
    ShowWindow(hwnd, SW_SHOWNOACTIVATE);
    return (jlong)(intptr_t)h;
}

/*
 * 0x272DA4330  attach
 * The registerOverlay table registers this as "(JJII)Z"; the table in JNI_OnLoad registers it as "(JJ)Z" (that is how the binary has it).
 * Purpose: make the overlay follow the client area of the target window (the game window), shown only while that window is in the foreground.
 */
JNIEXPORT jboolean JNICALL
Java_hachimi_client_obs_NativeOverlay_attach(JNIEnv *env, jclass cls,
                                             jlong handle, jlong targetHwnd, jint width, jint height)
{
    OverlayHandle *h = (OverlayHandle *)(intptr_t)handle;
    HWND target = (HWND)(intptr_t)targetHwnd;
    if (!h || !h->hwnd || !target)
        return JNI_FALSE;

    /* Target is not the foreground window (and the foreground window is not its child) -> hide the overlay */
    HWND fg = GetForegroundWindow();
    if (target != fg && !(fg && IsChild(target, fg))) {
        if (h->visible) {
            ShowWindow(h->hwnd, SW_HIDE);
            h->visible = JNI_FALSE;
        }
        return JNI_TRUE;
    }

    /* Temporarily switch the thread to Per-Monitor-V2 DPI so physical pixel coordinates are read */
    typedef DPI_AWARENESS_CONTEXT (WINAPI *PFN_SetTDAC)(DPI_AWARENESS_CONTEXT);
    PFN_SetTDAC setTDAC = (PFN_SetTDAC)GetProcAddress(GetModuleHandleW(L"user32.dll"),
                                                     "SetThreadDpiAwarenessContext");
    DPI_AWARENESS_CONTEXT oldCtx = NULL;
    if (setTDAC)
        oldCtx = setTDAC(DPI_AWARENESS_CONTEXT_PER_MONITOR_AWARE_V2);   /* (-4) */

    RECT rc = {0};
    if (!GetClientRect(target, &rc)) {
        if (oldCtx) setTDAC(oldCtx);
        return JNI_FALSE;
    }
    POINT pt = { rc.left, rc.top };
    ClientToScreen(target, &pt);
    if (width  <= 0) width  = rc.right  - rc.left;
    if (height <= 0) height = rc.bottom - rc.top;
    if (oldCtx) setTDAC(oldCtx);
    if (width <= 0 || height <= 0)
        return JNI_FALSE;

    UINT flags;
    if (h->width == width && h->height == height && h->x == pt.x && h->y == pt.y) {
        if (h->visible)
            return JNI_TRUE;                       /* nothing changed and already visible */
        flags = SWP_NOSENDCHANGING | SWP_SHOWWINDOW | SWP_NOACTIVATE;   /* 0x450 */
    } else {
        h->width  = width;
        h->height = height;
        flags = h->visible ? (SWP_NOSENDCHANGING | SWP_NOACTIVATE)      /* 0x410 */
                           : (SWP_NOSENDCHANGING | SWP_SHOWWINDOW | SWP_NOACTIVATE);
    }
    h->x = pt.x;
    h->y = pt.y;
    SetWindowPos(h->hwnd, HWND_TOPMOST, pt.x, pt.y, width, height, flags);
    h->visible = JNI_TRUE;
    return JNI_TRUE;
}

/*
 * 0x272DA45C0  blit (J[III)Z
 * Takes ARGB int[] pixels from Java, premultiplies alpha, and pushes them to the layered window with UpdateLayeredWindow.
 * (The original uses SSE2 to process 4 pixels at a time; x * 0x80808081 >> 39 is division by 255. Written here as the equivalent scalar loop.)
 */
JNIEXPORT jboolean JNICALL
Java_hachimi_client_obs_NativeOverlay_blit(JNIEnv *env, jclass cls,
                                           jlong handle, jintArray pixels, jint width, jint height)
{
    OverlayHandle *h = (OverlayHandle *)(intptr_t)handle;
    if (!h || !h->hwnd || !pixels || width <= 0 || height <= 0)
        return JNI_FALSE;

    int count = width * height;
    if (count > (*env)->GetArrayLength(env, pixels))
        return JNI_FALSE;

    BITMAPINFO bmi = {0};
    bmi.bmiHeader.biSize        = sizeof(BITMAPINFOHEADER);
    bmi.bmiHeader.biWidth       = width;
    bmi.bmiHeader.biHeight      = -height;         /* top-down */
    bmi.bmiHeader.biPlanes      = 1;
    bmi.bmiHeader.biBitCount    = 32;
    bmi.bmiHeader.biCompression = BI_RGB;

    void *bits = NULL;
    HDC screen = GetDC(NULL);
    HBITMAP dib = CreateDIBSection(screen, &bmi, DIB_RGB_COLORS, &bits, NULL, 0);
    ReleaseDC(NULL, screen);
    if (!dib || !bits)
        return JNI_FALSE;                          /* original also skips DeleteObject when dib!=NULL && bits==NULL */

    const jint *src = (*env)->GetPrimitiveArrayCritical(env, pixels, NULL);
    if (!src) {
        DeleteObject(dib);
        return JNI_FALSE;
    }

    UINT32 *dst = (UINT32 *)bits;
    for (int i = 0; i < count; i++) {
        UINT32 p = (UINT32)src[i];
        UINT32 a = p >> 24;
        dst[i] = a == 0 ? 0
               : (p & 0xFF000000u)
               | ((((p >> 16) & 0xFF) * a / 255) << 16)
               | ((((p >>  8) & 0xFF) * a / 255) <<  8)
               |  (((p      ) & 0xFF) * a / 255);
    }
    (*env)->ReleasePrimitiveArrayCritical(env, pixels, (void *)src, JNI_ABORT);

    HDC mem = CreateCompatibleDC(NULL);
    HGDIOBJ old = SelectObject(mem, dib);
    RECT wr = {0};
    GetWindowRect(h->hwnd, &wr);
    POINT ptDst = { wr.left, wr.top }, ptSrc = { 0, 0 };
    SIZE  size  = { width, height };
    BLENDFUNCTION bf = { AC_SRC_OVER, 0, 0xFF, AC_SRC_ALPHA };   /* 0x01FF0000 */
    UpdateLayeredWindow(h->hwnd, NULL, &ptDst, &size, mem, &ptSrc, 0, &bf, ULW_ALPHA);
    SelectObject(mem, old);
    DeleteDC(mem);
    DeleteObject(dib);
    return JNI_TRUE;
}

/* 0x272DA4A80  hide (J)Z   (does not clear h->visible) */
JNIEXPORT jboolean JNICALL
Java_hachimi_client_obs_NativeOverlay_hide(JNIEnv *env, jclass cls, jlong handle)
{
    OverlayHandle *h = (OverlayHandle *)(intptr_t)handle;
    if (!h || !h->hwnd)
        return JNI_FALSE;
    ShowWindow(h->hwnd, SW_HIDE);
    return JNI_TRUE;
}

/* 0x272DA4AB0  destroy (J)V */
JNIEXPORT void JNICALL
Java_hachimi_client_obs_NativeOverlay_destroy(JNIEnv *env, jclass cls, jlong handle)
{
    OverlayHandle *h = (OverlayHandle *)(intptr_t)handle;
    if (!h)
        return;
    if (h->hwnd)
        DestroyWindow(h->hwnd);
    operator_delete(h);                            /* j_j_free */
}

/*
 * 0x272DA4AF0  isExcluded (J)Z
 * Just returns the flag that create set to 1. SetWindowDisplayAffinity does not appear in the import table, and none of the
 * functions reachable from the exports resolve it dynamically, so this flag does not mean the window is really excluded from capture.
 */
JNIEXPORT jboolean JNICALL
Java_hachimi_client_obs_NativeOverlay_isExcluded(JNIEnv *env, jclass cls, jlong handle)
{
    OverlayHandle *h = (OverlayHandle *)(intptr_t)handle;
    return h ? h->excluded : JNI_FALSE;
}

/* ---------------------------------------------------------------------------------------------- */
/* Registration (protection-layer entries trimmed; only the overlay part is kept)                  */
/* ---------------------------------------------------------------------------------------------- */

static const JNINativeMethod kOverlayMethods[] = {
    { "supported",  "()Z",      (void *)Java_hachimi_client_obs_NativeOverlay_supported  },
    { "create",     "(II)J",    (void *)Java_hachimi_client_obs_NativeOverlay_create     },
    { "attach",     "(JJII)Z",  (void *)Java_hachimi_client_obs_NativeOverlay_attach     }, /* "(JJ)Z" in JNI_OnLoad */
    { "blit",       "(J[III)Z", (void *)Java_hachimi_client_obs_NativeOverlay_blit       },
    { "hide",       "(J)Z",     (void *)Java_hachimi_client_obs_NativeOverlay_hide       },
    { "destroy",    "(J)V",     (void *)Java_hachimi_client_obs_NativeOverlay_destroy    },
    { "isExcluded", "(J)Z",     (void *)Java_hachimi_client_obs_NativeOverlay_isExcluded },
};

/* 0x272DA26A0  NativeCore.registerOverlay(Class) : registers the 7 methods above on the given class */
static void JNICALL registerOverlay(JNIEnv *env, jclass self, jclass target)
{
    if (!target)
        return;
    (*env)->RegisterNatives(env, target, kOverlayMethods, 7);
    (*env)->ExceptionClear(env);
}

/*
 * 0x272DA39E0  JNI_OnLoad
 * Original flow:
 *   1. GetEnv(JNI_VERSION_1_8); on failure return JNI_ERR
 *   2. FindClass "hachimi/NativeCore", falling back to "net/minecraftforge/common/internal/util/ClassHelper",
 *      and register registerNative / registerCrypt / registerGuard / registerOverlay on it (the first three are protection layer, removed)
 *   3. FindClass "hachimi/client/obs/NativeOverlay", falling back to
 *      "net/minecraftforge/common/internal/util/EnvironmentHelper", and register the 7 overlay methods
 *   4. return JNI_VERSION_1_8
 * The ExceptionClear after each FindClass failure is kept.
 */
JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved)
{
    JNIEnv *env = NULL;
    if ((*vm)->GetEnv(vm, (void **)&env, JNI_VERSION_1_8) != JNI_OK)
        return JNI_ERR;

    static const char *const kOverlayClasses[] = {
        "hachimi/client/obs/NativeOverlay",
        "net/minecraftforge/common/internal/util/EnvironmentHelper",   /* decoy name */
        NULL,
    };
    for (const char *const *name = kOverlayClasses; *name; ++name) {
        jclass c = (*env)->FindClass(env, *name);
        if (c) {
            (*env)->RegisterNatives(env, c, kOverlayMethods, 7);
            (*env)->ExceptionClear(env);
            break;
        }
        (*env)->ExceptionClear(env);
    }
    return JNI_VERSION_1_8;
}

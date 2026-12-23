// Puente entre Cartucho y los emuladores que van dentro de la app.
//
// 1. Los juegos de disco pesan varios gigas y Android solo nos los da ya abiertos, sin una ruta que el emulador pueda usar.
//    Se le da la ruta de un archivo hueco del mismo tamaño y, en cuanto lo abre, se cambia por el juego de verdad (solo lectura).
// 2. Algunos emuladores dejan activos ajustes gráficos con los que LibretroDroid pinta la pantalla en negro. Se quitan antes de pintar.
// 3. LibretroDroid no hace cuatro cosas que sí hace RetroArch y con las que cuentan los emuladores grandes: decirles qué mandos hay,
//    darles una pantalla fija donde dibujar imágenes de cualquier tamaño, seguir los cambios de 60 a 50 imágenes por segundo y cambiar de disco en todos.
//
// Para todo ello se sustituyen unas pocas funciones en la tabla de enlaces (GOT) de cada biblioteca.
#include <android/log.h>
#include <dlfcn.h>
#include <elf.h>
#include <errno.h>
#include <fcntl.h>
#include <GLES3/gl31.h>
#include <jni.h>
#include <link.h>
#include <malloc.h>
#include <stdarg.h>
#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <sys/mman.h>
#include <sys/stat.h>
#include <time.h>
#include <unistd.h>

#define LOG(...) __android_log_print(ANDROID_LOG_INFO, "Puente", __VA_ARGS__)
#define MAX 128

static JavaVM *vm; static jclass cls; static jmethodID ask;
static struct { dev_t dev; ino_t ino; } fake[MAX]; static int fakes;

// Si lo que se acaba de abrir es uno de los archivos huecos, pone el juego en su lugar.
static void swap(int fd) {
    struct stat s; int e = errno;
    if (fd >= 0 && fakes && !fstat(fd, &s)) for (int i = 0; i < fakes; i++) if (fake[i].ino == s.st_ino && fake[i].dev == s.st_dev) {
        JNIEnv *env = NULL; int mine = (*vm)->GetEnv(vm, (void **) &env, JNI_VERSION_1_6) == JNI_EDETACHED;
        if (mine && (*vm)->AttachCurrentThread(vm, &env, NULL) != JNI_OK) break;
        // Cada vez se pide uno nuevo: así cada lector lleva su propia posición.
        int real = (*env)->CallStaticIntMethod(env, cls, ask, i);
        if ((*env)->ExceptionCheck(env)) { (*env)->ExceptionClear(env); real = -1; }
        if (mine) (*vm)->DetachCurrentThread(vm);
        if (real >= 0) { dup3(real, fd, O_CLOEXEC); close(real); } else LOG("no se pudo abrir el juego %d", i);
        break;
    }
    errno = e;
}

#define MODE(last) int mode = 0; if (flags & (O_CREAT | O_TMPFILE)) { va_list a; va_start(a, last); mode = va_arg(a, int); va_end(a); }
static int my_open(const char *p, int flags, ...) { MODE(flags) int fd = open(p, flags, mode); swap(fd); return fd; }
static int my_open2(const char *p, int flags) { int fd = open(p, flags, 0); swap(fd); return fd; }
static int my_openat(int d, const char *p, int flags, ...) { MODE(flags) int fd = openat(d, p, flags, mode); swap(fd); return fd; }
static int my_openat2(int d, const char *p, int flags) { int fd = openat(d, p, flags, 0); swap(fd); return fd; }
static FILE *my_fopen(const char *p, const char *m) { FILE *f = fopen(p, m); if (f) swap(fileno(f)); return f; }

// LibretroDroid llama a esta función una vez por imagen, justo antes de pintarla.
// LibretroDroid pinta con los vértices en su propia memoria, y eso solo vale con el objeto de vértices 0, que comparte con el emulador.
// Aquí se le da uno propio, con sus búferes, que nadie más toca.
static struct { GLuint vao, vbo[2]; } paint;

static void my_clear(GLfloat r, GLfloat g, GLfloat b, GLfloat a) {
    if (!paint.vao) { glGenVertexArrays(1, &paint.vao); glGenBuffers(2, paint.vbo); }
    glBindVertexArray(paint.vao);
    glDisable(GL_SCISSOR_TEST); glDisable(GL_BLEND); glDisable(GL_CULL_FACE); glDisable(GL_STENCIL_TEST); glDisable(GL_RASTERIZER_DISCARD);
    glColorMask(GL_TRUE, GL_TRUE, GL_TRUE, GL_TRUE); glDepthMask(GL_TRUE);
    glBindSampler(0, 0); glBindSampler(1, 0);
    glClearColor(r, g, b, a);
}

static void my_vertices(GLuint i, GLint n, GLenum type, GLboolean norm, GLsizei stride, const void *from) {
    glBindBuffer(GL_ARRAY_BUFFER, paint.vbo[i & 1]); glBufferData(GL_ARRAY_BUFFER, 6 * n * (GLsizeiptr) sizeof(GLfloat), from, GL_STREAM_DRAW); // Siempre pinta dos triángulos.
    glVertexAttribPointer(i, n, type, norm, stride, NULL); glBindBuffer(GL_ARRAY_BUFFER, 0);
}

// ---- Lo que LibretroDroid no hace ----

// Lo justo de libretro.h.
typedef struct { unsigned base_w, base_h, max_w, max_h; float aspect; } Geometry;
typedef struct { Geometry g; struct { double fps, rate; } t; } AvInfo;
typedef bool (*Env)(unsigned, void *); typedef void (*Video)(const void *, unsigned, unsigned, size_t);
typedef struct {
    int type; void (*reset)(void); uintptr_t (*screen)(void); void *(*proc)(const char *); bool depth, stencil, bottom_left; unsigned major, minor;
} HwRender;
enum { GLES2 = 2, GLES3 = 4, GLES_VERSION = 5 };
#define SET_DISKS 13
#define SET_HW_RENDER 14
#define SET_AV_INFO 32
#define SET_GEOMETRY 37
#define SET_DISKS_EXT 58
#define DRAWN ((const void *) -1)
#define JOYPAD 1

static struct {
    void (*set_env)(Env); void (*set_video)(Video); bool (*load)(const void *); void (*run)(void); void (*av_info)(AvInfo *);
    void (*set_pad)(unsigned, unsigned); Env env; Video video; uintptr_t (*screen)(void); void *(*proc)(const char *);
    unsigned w, h, last_w, last_h; float aspect; double fps, now, due, last, late, cost; bool skip, missed;
} core;

// Pantalla donde dibuja el emulador. LibretroDroid destruye la suya y crea otra cada vez que cambia el tamaño, y hay emuladores
// que solo preguntan una vez dónde dibujar. Esta conserva siempre su número: solo crece.
static struct { GLuint id, color, depth; unsigned w, h; bool with_depth, with_stencil, moved; } box;

static void grow(unsigned w, unsigned h) {
    if (box.id && w <= box.w && h <= box.h) return;
    GLint draw, read, tex, buffer, max; glGetIntegerv(GL_MAX_TEXTURE_SIZE, &max);
    glGetIntegerv(GL_DRAW_FRAMEBUFFER_BINDING, &draw); glGetIntegerv(GL_READ_FRAMEBUFFER_BINDING, &read); glGetIntegerv(GL_TEXTURE_BINDING_2D, &tex); glGetIntegerv(GL_RENDERBUFFER_BINDING, &buffer);
    if (w < box.w) w = box.w;
    if (h < box.h) h = box.h;
    if (w > (unsigned) max) w = max;
    if (h > (unsigned) max) h = max;
    const GLuint old_color = box.color, old_depth = box.depth;
    if (!box.id) glGenFramebuffers(1, &box.id);
    glBindFramebuffer(GL_FRAMEBUFFER, box.id);
    glGenTextures(1, &box.color); glBindTexture(GL_TEXTURE_2D, box.color); glTexStorage2D(GL_TEXTURE_2D, 1, GL_RGBA8, w, h);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
    glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, box.color, 0);
    if (box.with_depth) {
        glGenRenderbuffers(1, &box.depth); glBindRenderbuffer(GL_RENDERBUFFER, box.depth);
        glRenderbufferStorage(GL_RENDERBUFFER, box.with_stencil ? GL_DEPTH24_STENCIL8 : GL_DEPTH_COMPONENT24, w, h);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, box.with_stencil ? GL_DEPTH_STENCIL_ATTACHMENT : GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, box.depth);
    }
    box.w = w; box.h = h; LOG("pantalla de %ux%u: %x", w, h, glCheckFramebufferStatus(GL_FRAMEBUFFER));
    if (old_color) glDeleteTextures(1, &old_color);
    if (old_depth) glDeleteRenderbuffers(1, &old_depth);
    glBindFramebuffer(GL_DRAW_FRAMEBUFFER, draw); glBindFramebuffer(GL_READ_FRAMEBUFFER, read); glBindTexture(GL_TEXTURE_2D, (GLuint) tex == old_color ? 0 : tex); glBindRenderbuffer(GL_RENDERBUFFER, (GLuint) buffer == old_depth ? 0 : buffer);
}

static uintptr_t my_screen(void) { grow(core.w ? core.w : 640, core.h ? core.h : 480); return box.id; }

// Flycast borra a veces el objeto de vértices 0. No debería pasar nada, pero la consola virtual de Android se queda en negro.
static void my_delete_vaos(GLsizei n, const GLuint *ids) { for (GLsizei i = 0; i < n; i++) if (ids[i]) glDeleteVertexArrays(1, &ids[i]); }
static void *my_proc(const char *name) { return strcmp(name, "glDeleteVertexArrays") ? core.proc(name) : (void *) my_delete_vaos; }

static bool hw_render(HwRender *h) {
    // LibretroDroid dice que sí a todo, pero solo sabe pintar con OpenGL ES. Con un no, el emulador prueba con otra cosa.
    GLint major = 0, minor = 0; glGetIntegerv(GL_MAJOR_VERSION, &major); glGetIntegerv(GL_MINOR_VERSION, &minor);
    if (h->type != GLES2 && h->type != GLES3 && h->type != GLES_VERSION) return false;
    if (h->type == GLES_VERSION && major && h->major * 10 + h->minor > (unsigned) (major * 10 + minor)) return false;
    box.with_depth = h->depth; box.with_stencil = h->stencil;
    if (!core.env(SET_HW_RENDER, h)) return false;
    core.screen = h->screen; h->screen = my_screen; core.proc = h->proc; if (core.proc) h->proc = my_proc;
    return true;
}

static bool my_env(unsigned cmd, void *data) {
    if (cmd == SET_HW_RENDER && data) return hw_render(data);
    // Dolphin solo ofrece cambiar de disco de la forma moderna, que LibretroDroid no conoce. Empieza por lo mismo que la antigua.
    if (cmd == SET_DISKS_EXT && data) return core.env(SET_DISKS, data);
    if ((cmd != SET_AV_INFO && cmd != SET_GEOMETRY) || !data) return core.env(cmd, data);
    AvInfo i = {0}; i.g = *(const Geometry *) data;
    if (cmd == SET_AV_INFO) { i = *(const AvInfo *) data; if (i.t.fps > 1) core.now = i.t.fps; }
    if (i.g.aspect <= 0 && i.g.base_h) i.g.aspect = (float) i.g.base_w / (float) i.g.base_h;
    core.aspect = i.g.aspect;
    if (core.screen && box.id && i.g.max_w * i.g.max_h <= 1 << 22) grow(i.g.max_w, i.g.max_h);
    // LibretroDroid toma el tamaño "base" como el de la imagen, y en estos emuladores es solo orientativo.
    if (core.w) { i.g.base_w = core.w; i.g.base_h = core.h; }
    return core.env(cmd, &i);
}

static void my_video(const void *data, unsigned w, unsigned h, size_t pitch) {
    if (core.skip && core.screen && (!data || data == DRAWN)) { if (data) { core.missed = true; core.last_w = w; core.last_h = h; } return; }
    if (data == DRAWN && core.screen && box.id && w && h) {
        if (w != core.w || h != core.h) {
            core.w = w; core.h = h; box.moved = true;
            Geometry g = {w, h, w, h, core.aspect > 0 ? core.aspect : (float) w / (float) h}; core.env(SET_GEOMETRY, &g);
        } else if (box.moved) { box.moved = false; core.video(data, w, h, pitch); } // Aquí es cuando LibretroDroid cambia de verdad su pantalla.
        GLint size[2] = {(GLint) w, (GLint) h}, tex = 0; const GLuint to = (GLuint) core.screen();
        glDisable(GL_SCISSOR_TEST); glBindFramebuffer(GL_READ_FRAMEBUFFER, box.id); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, to);
        if (box.moved) glGetFramebufferAttachmentParameteriv(GL_DRAW_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME, &tex);
        if (tex) { glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, tex); glGetTexLevelParameteriv(GL_TEXTURE_2D, 0, GL_TEXTURE_WIDTH, &size[0]); glGetTexLevelParameteriv(GL_TEXTURE_2D, 0, GL_TEXTURE_HEIGHT, &size[1]); glBindTexture(GL_TEXTURE_2D, 0); }
        glBlitFramebuffer(0, 0, w, h, 0, 0, size[0], size[1], GL_COLOR_BUFFER_BIT, size[0] == (GLint) w && size[1] == (GLint) h ? GL_NEAREST : GL_LINEAR);
        glBindFramebuffer(GL_FRAMEBUFFER, 0); grow(w, h);
    }
    if (!data && core.missed) { core.missed = false; my_video(DRAWN, core.last_w, core.last_h, 0); return; }
    if (data) { core.last_w = w; core.last_h = h; core.missed = false; }
    core.video(data, w, h, pitch);
}

static void my_set_env(Env e) { core.env = e; core.set_env(my_env); }
static void my_set_video(Video v) { core.video = v; core.set_video(my_video); }

static void my_av_info(AvInfo *i) {
    memset(&paint, 0, sizeof paint); memset(&box.id, 0, offsetof(__typeof__(box), with_depth)); // Se llama al estrenar pantalla: lo anterior ya no existe.
    core.av_info(i); core.fps = i->t.fps; if (core.now < 1) core.now = core.fps;
    if (i->g.aspect <= 0 && i->g.base_h) i->g.aspect = (float) i->g.base_w / (float) i->g.base_h;
    core.aspect = i->g.aspect;
}

static bool my_load(const void *game) {
    if (!core.load(game)) return false;
    for (unsigned p = 0; core.screen && core.set_pad && p < 4; p++) core.set_pad(p, JOYPAD);
    return true;
}

static double seconds(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return (double) t.tv_sec + (double) t.tv_nsec / 1e9; }

// LibretroDroid llama una vez por cada imagen que enseña la pantalla, al ritmo que tenía el juego al abrirse. Aquí se corrigen dos cosas:
// si el juego cambia de ritmo, se salta o se repite alguna llamada; y si la pantalla no llega a tiempo, se hace alguna de más sin pintarla,
// para que el juego y el sonido no vayan a cámara lenta.
static void my_run(void) {
    const double start = seconds(), gone = start - core.last; int runs = 0;
    core.due += core.fps > 1 && core.now > 1 ? core.now / core.fps : 1;
    while (core.due >= .999 && runs < 3) { core.due -= 1; runs++; }
    if (core.now > 1 && core.last > 0 && gone < .25) {
        core.late += gone * core.now - runs;
        if (core.late < -1) core.late = -1;
        if (core.late > 4) core.late = 4;
        while (core.late >= 1 && runs && runs < 4 && core.cost < .8 / core.now) { core.late -= 1; runs++; }
    } else core.late = 0;
    core.last = start; core.missed = false;
    if (!runs) core.video(NULL, core.last_w, core.last_h, 0);
    for (int i = 0; i < runs; i++) {
        core.skip = i < runs - 1; const double a = seconds(); core.run();
        if (core.skip) core.cost += (seconds() - a - core.cost) / 8; else if (runs == 1) core.cost *= .98; // Solo se mide sin pintar.
    }
    core.skip = false;
}

static void *my_dlsym(void *lib, const char *name) {
    void *real = dlsym(lib, name); if (!real) return NULL;
#define WRAP(n, field, mine) if (!strcmp(name, n)) { *(void **) &core.field = real; return (void *) mine; }
    if (!strcmp(name, "retro_cheat_reset")) { memset(&core, 0, sizeof core); memset(&box, 0, sizeof box); } // Es la primera que pide al cargar un emulador.
    if (!strcmp(name, "retro_set_controller_port_device")) *(void **) &core.set_pad = real;
    WRAP("retro_set_environment", set_env, my_set_env) WRAP("retro_set_video_refresh", set_video, my_set_video)
    WRAP("retro_load_game", load, my_load) WRAP("retro_run", run, my_run) WRAP("retro_get_system_av_info", av_info, my_av_info)
    return real;
}

typedef struct { const char *name; void *to; } Swap;
static const Swap FILES[] = {
    {"open", my_open}, {"open64", my_open}, {"__open_2", my_open2}, {"openat", my_openat}, {"openat64", my_openat}, {"__openat_2", my_openat2}, {"fopen", my_fopen}, {"fopen64", my_fopen}, {0}
};
static const Swap SCREEN[] = { {"glClearColor", my_clear}, {"glVertexAttribPointer", my_vertices}, {"dlsym", my_dlsym}, {0} };

#ifdef __LP64__
typedef ElfW(Rela) Rel;
#define SYM ELF64_R_SYM
#define TYPE ELF64_R_TYPE
#define T_REL DT_RELA
#define T_RELSZ DT_RELASZ
#else
typedef ElfW(Rel) Rel;
#define SYM ELF32_R_SYM
#define TYPE ELF32_R_TYPE
#define T_REL DT_REL
#define T_RELSZ DT_RELSZ
#endif
#if defined(__aarch64__)
#define GOOD(t) ((t) == R_AARCH64_JUMP_SLOT || (t) == R_AARCH64_GLOB_DAT || (t) == R_AARCH64_ABS64)
#elif defined(__arm__)
#define GOOD(t) ((t) == R_ARM_JUMP_SLOT || (t) == R_ARM_GLOB_DAT || (t) == R_ARM_ABS32)
#elif defined(__x86_64__)
#define GOOD(t) ((t) == R_X86_64_JUMP_SLOT || (t) == R_X86_64_GLOB_DAT || (t) == R_X86_64_64)
#else
#define GOOD(t) ((t) == R_386_JMP_SLOT || (t) == R_386_GLOB_DAT || (t) == R_386_32)
#endif

typedef struct { const char *lib; const Swap *with; int n; } Job;

static int visit(struct dl_phdr_info *in, size_t size, void *data) {
    Job *job = data; (void) size;
    if (!in->dlpi_name || !strstr(in->dlpi_name, job->lib)) return 0;
    const ElfW(Addr) base = in->dlpi_addr; const ElfW(Dyn) *d = NULL; ElfW(Addr) ro = 0, roEnd = 0;
    for (int i = 0; i < in->dlpi_phnum; i++) {
        const ElfW(Phdr) *p = &in->dlpi_phdr[i];
        if (p->p_type == PT_DYNAMIC) d = (const ElfW(Dyn) *) (base + p->p_vaddr);
        if (p->p_type == PT_GNU_RELRO) { ro = base + p->p_vaddr; roEnd = ro + p->p_memsz; }
    }
    if (!d) return 0;
    const ElfW(Sym) *sym = NULL; const char *str = NULL; const Rel *rel[2] = {0}; size_t len[2] = {0};
    for (; d->d_tag != DT_NULL; d++) switch (d->d_tag) {
        case DT_SYMTAB: sym = (const ElfW(Sym) *) (base + d->d_un.d_ptr); break;
        case DT_STRTAB: str = (const char *) (base + d->d_un.d_ptr); break;
        case DT_JMPREL: rel[0] = (const Rel *) (base + d->d_un.d_ptr); break;
        case DT_PLTRELSZ: len[0] = d->d_un.d_val; break;
        case T_REL: rel[1] = (const Rel *) (base + d->d_un.d_ptr); break;
        case T_RELSZ: len[1] = d->d_un.d_val; break;
        default: break;
    }
    if (!sym || !str) return 0;
    const ElfW(Addr) page = (ElfW(Addr)) sysconf(_SC_PAGESIZE);
    for (int k = 0; k < 2; k++) for (size_t i = 0; rel[k] && i < len[k] / sizeof(Rel); i++) {
        const Rel *r = &rel[k][i]; const size_t s = SYM(r->r_info);
        if (!s || !GOOD(TYPE(r->r_info)) || sym[s].st_shndx != SHN_UNDEF) continue;
        const char *name = str + sym[s].st_name;
        for (const Swap *w = job->with; w->name; w++) if (!strcmp(name, w->name)) {
            void **slot = (void **) (base + r->r_offset); const ElfW(Addr) at = (ElfW(Addr)) slot, first = at & ~(page - 1);
            const size_t span = (at + sizeof(void *) - first + page - 1) & ~(page - 1);
            if (mprotect((void *) first, span, PROT_READ | PROT_WRITE)) { LOG("%s: %s", name, strerror(errno)); break; }
            *slot = w->to; job->n++;
            if (at >= ro && at < roEnd) mprotect((void *) first, span, PROT_READ);
            break;
        }
    }
    return 0;
}

static int replace(const char *lib, const Swap *with) { Job j = {lib, with, 0}; dl_iterate_phdr(visit, &j); return j.n; }

// Antes de que LibretroDroid cargue el emulador.
JNIEXPORT jint JNICALL Java_app_cartucho_Puente_prepare(JNIEnv *env, jclass c) { (void) env; (void) c; return replace("liblibretrodroid.so", SCREEN); }

// core: nombre de la biblioteca del emulador, ya cargada. paths: los archivos huecos. Devuelve cuántas funciones se han cambiado.
JNIEXPORT jint JNICALL Java_app_cartucho_Puente_attach(JNIEnv *env, jclass c, jstring core, jobjectArray paths) {
    if (!cls) { cls = (*env)->NewGlobalRef(env, c); ask = (*env)->GetStaticMethodID(env, c, "open", "(I)I"); }
    fakes = 0; const int count = (*env)->GetArrayLength(env, paths);
    for (int i = 0; i < count && i < MAX; i++) {
        jstring s = (*env)->GetObjectArrayElement(env, paths, i); const char *p = (*env)->GetStringUTFChars(env, s, NULL); struct stat st;
        if (!stat(p, &st)) { fake[i].dev = st.st_dev; fake[i].ino = st.st_ino; } else { fake[i].dev = 0; fake[i].ino = 0; }
        (*env)->ReleaseStringUTFChars(env, s, p); (*env)->DeleteLocalRef(env, s); fakes = i + 1;
    }
    const char *lib = (*env)->GetStringUTFChars(env, core, NULL);
    const int files = count ? replace(lib, FILES) : 0;
    (*env)->ReleaseStringUTFChars(env, core, lib);
    LOG("archivos %d de %d", files, count);
    return count ? files : 1;
}

// M_PURGE existe desde Android 9; en los anteriores no hace nada.
JNIEXPORT void JNICALL Java_app_cartucho_Puente_trim(JNIEnv *env, jclass c) { (void) env; (void) c; mallopt(-101, 0); }

JNIEXPORT jint JNI_OnLoad(JavaVM *v, void *x) { (void) x; vm = v; return JNI_VERSION_1_6; }

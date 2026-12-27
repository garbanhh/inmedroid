// Puente entre Cartucho y los emuladores que van dentro de la app.
//
// 1. Los juegos de disco pesan varios gigas y Android solo nos los da ya abiertos, sin una ruta que el emulador pueda usar.
//    Se le da la ruta de un archivo hueco del mismo tamaño y, en cuanto lo abre, se cambia por el juego de verdad (solo lectura).
// 2. Algunos emuladores dejan activos ajustes gráficos con los que LibretroDroid pinta la pantalla en negro. Se quitan antes de pintar.
// 3. LibretroDroid no hace cuatro cosas que sí hace RetroArch y con las que cuentan los emuladores grandes: decirles qué mandos hay,
//    darles una pantalla fija donde dibujar imágenes de cualquier tamaño, seguir los cambios de 60 a 50 imágenes por segundo y cambiar de disco en todos.
// 4. Mide a qué velocidad va el juego, y hasta dónde llegaría sin el tope de la pantalla. Con eso se eligen sus ajustes: ver Tuner.kt.
//
// 5. El de Saturn guarda la partida pasando por un archivo temporal, y Android no deja a las apps usar la carpeta donde se crean. Se le da otra.
// 6. Los de Neo Geo CD, PC Engine CD y 3DO rechazan los discos .chd antiguos: les falta un dato que los nuevos sí llevan. Se les enseña el disco con él puesto.
// 7. LibretroDroid solo sabe de mandos. Los ordenadores antiguos necesitan un teclado: aquí se les cuenta qué teclas están apretadas, de las dos formas en que lo preguntan.
// 8. Los discos y las cintas de aquellos ordenadores tardaban minutos en cargar. El emulador avisa de cuándo está cargando, y entonces se corre todo lo que se puede.
//
// Para todo ello se sustituyen unas pocas funciones en la tabla de enlaces (GOT) de cada biblioteca.
#define _GNU_SOURCE // Por funopen64.
#include <android/log.h>
#include <dlfcn.h>
#include <elf.h>
#include <errno.h>
#include <fcntl.h>
#include <GLES3/gl31.h>
#include <jni.h>
#include <link.h>
#include <malloc.h>
#include <math.h>
#include <signal.h>
#include <stdarg.h>
#include <stdatomic.h>
#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <stdlib.h>
#include <sys/mman.h>
#include <sys/stat.h>
#include <time.h>
#include <unistd.h>

#define LOG(...) __android_log_print(ANDROID_LOG_INFO, "Puente", __VA_ARGS__)

static JavaVM *vm; static jclass cls; static jmethodID ask;
static struct hollow { dev_t dev; ino_t ino; } *fake; static int fakes;

// Si lo que se acaba de abrir es uno de los archivos huecos, pone el juego en su lugar.
static bool swap(int fd) {
    struct stat s; int e = errno; bool done = false;
    if (fd >= 0 && fakes && !fstat(fd, &s)) for (int i = 0; i < fakes; i++) if (fake[i].ino == s.st_ino && fake[i].dev == s.st_dev) {
        JNIEnv *env = NULL; int mine = (*vm)->GetEnv(vm, (void **) &env, JNI_VERSION_1_6) == JNI_EDETACHED;
        if (mine && (*vm)->AttachCurrentThread(vm, &env, NULL) != JNI_OK) break;
        // Cada vez se pide uno nuevo: así cada lector lleva su propia posición.
        int real = (*env)->CallStaticIntMethod(env, cls, ask, i);
        if ((*env)->ExceptionCheck(env)) { (*env)->ExceptionClear(env); real = -1; }
        if (mine) (*vm)->DetachCurrentThread(vm);
        if (real >= 0) { done = dup3(real, fd, O_CLOEXEC) >= 0; close(real); } else LOG("no se pudo abrir el juego %d", i);
        break;
    }
    errno = e; return done;
}

// Un disco .chd de los antiguos (versiones 3 y 4), con una nota de más: lo que mide cada sector. El lector que usan estos emuladores (rchd) no lo calcula bien
// sin ella y da el disco por malo. La nota va detrás del final del archivo y el principio apunta a ella; el archivo del juego no se toca.
#define SECTOR 2448
typedef struct { FILE *from; int fd; off64_t at, size; uint8_t meta[8], note[25]; } Disc;
static uint32_t be32(const uint8_t *p) { return (uint32_t) p[0] << 24 | (uint32_t) p[1] << 16 | (uint32_t) p[2] << 8 | p[3]; }

// Copia a lo leído ([at], [n]) la parte que le toque de un trozo que está en otro sitio.
static void lay(char *to, off64_t at, off64_t n, const uint8_t *with, off64_t where, off64_t len) {
    for (off64_t i = where > at ? where : at; i < where + len && i < at + n; i++) to[i - at] = (char) with[i - where];
}
static int disc_read(void *c, char *to, int n) {
    Disc *d = c; const off64_t left = d->size + (off64_t) sizeof d->note - d->at; if (n > left) n = left > 0 ? (int) left : 0;
    if (!n) return 0;
    if (d->at < d->size) { const ssize_t got = pread64(d->fd, to, d->size - d->at < n ? (size_t) (d->size - d->at) : (size_t) n, d->at); if (got <= 0) return (int) got; n = (int) got; }
    lay(to, d->at, n, d->meta, 36, sizeof d->meta); lay(to, d->at, n, d->note, d->size, sizeof d->note);
    d->at += n; return n;
}
static fpos64_t disc_seek(void *c, fpos64_t to, int from) {
    Disc *d = c; const off64_t at = to + (from == SEEK_CUR ? d->at : from == SEEK_END ? d->size + (off64_t) sizeof d->note : 0);
    if (at < 0) { errno = EINVAL; return -1; }
    return d->at = at;
}
static int disc_close(void *c) { Disc *d = c; const int r = fclose(d->from); free(d); return r; }

static bool older; // Este emulador los rechaza.
static FILE *disc(FILE *f) {
    uint8_t h[80]; struct stat s; const int fd = fileno(f);
    if (pread(fd, h, sizeof h, 0) != sizeof h || memcmp(h, "MComprHD", 8) || fstat(fd, &s)) return f;
    const uint32_t version = be32(h + 12), piece = version == 3 ? be32(h + 76) : version == 4 ? be32(h + 44) : 0;
    if (!piece || piece % SECTOR) return f; // Los nuevos ya llevan el dato, y los que no van por sectores de CD no son discos.
    Disc *d = calloc(1, sizeof *d); if (!d) return f;
    d->from = f; d->fd = fd; d->size = s.st_size;
    for (int i = 0; i < 8; i++) d->meta[i] = (uint8_t) ((uint64_t) d->size >> (56 - 8 * i));
    // Cuatro letras, lo que mide, dónde está la siguiente (la que antes era la primera) y el texto.
    memcpy(d->note, "INMD\0\0\0\011", 8); memcpy(d->note + 8, h + 36, 8); memcpy(d->note + 16, "BPS:2448", 9);
    FILE *seen = funopen64(d, disc_read, NULL, disc_seek, disc_close); if (!seen) { free(d); return f; }
    LOG("disco .chd de la versión %u", version); return seen;
}

#define MODE(last) int mode = 0; if (flags & (O_CREAT | O_TMPFILE)) { va_list a; va_start(a, last); mode = va_arg(a, int); va_end(a); }
static int my_open(const char *p, int flags, ...) { MODE(flags) int fd = open(p, flags, mode); swap(fd); return fd; }
static int my_open2(const char *p, int flags) { int fd = open(p, flags, 0); swap(fd); return fd; }
static int my_openat(int d, const char *p, int flags, ...) { MODE(flags) int fd = openat(d, p, flags, mode); swap(fd); return fd; }
static int my_openat2(int d, const char *p, int flags) { int fd = openat(d, p, flags, 0); swap(fd); return fd; }
static FILE *my_fopen(const char *p, const char *m) { FILE *f = fopen(p, m); return f && swap(fileno(f)) && older ? disc(f) : f; }

// Un archivo de paso, que desaparece al cerrarlo. El de Android los crea en una carpeta que las apps no pueden usar, y hay emuladores que ni lo comprueban.
static char passing[512];
static FILE *my_tmpfile(void) {
    char p[sizeof passing + 16]; snprintf(p, sizeof p, "%s/paso.XXXXXX", passing);
    const int fd = mkstemp(p); if (fd < 0) { LOG("sin archivo de paso: %s", strerror(errno)); return NULL; }
    unlink(p); FILE *f = fdopen(fd, "w+b"); if (!f) close(fd);
    return f;
}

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
typedef bool (*Env)(unsigned, void *); typedef void (*Video)(const void *, unsigned, unsigned, size_t); typedef size_t (*Sound)(const int16_t *, size_t);
typedef struct {
    int type; void (*reset)(void); uintptr_t (*screen)(void); void *(*proc)(const char *); bool depth, stencil, bottom_left; unsigned major, minor;
} HwRender;
enum { GLES2 = 2, GLES3 = 4, GLES_VERSION = 5 };
#define SET_KEYBOARD 12
#define SET_DISKS 13
#define SET_HW_RENDER 14
#define SET_AV_INFO 32
#define SET_GEOMETRY 37
#define SET_DISKS_EXT 58
#define SET_SOUND_STATUS 62
#define SET_FORMAT 10
#define SET_RUSH 64
#define GET_RUSH (49 | 0x10000)
#define CLEAR_WAITS (3 | 0x800000)
#define GET_WANTED (47 | 0x10000)
#define DRAWN ((const void *) -1)
#define JOYPAD 1
#define KEYBOARD 3

typedef int16_t (*Input)(unsigned, unsigned, unsigned, unsigned); typedef void (*Typed)(bool, unsigned, uint32_t, uint16_t);
typedef void (*Status)(bool, unsigned, bool);
typedef void (*Drop)(int16_t, int16_t);

static struct {
    void (*set_env)(Env); void (*set_video)(Video); bool (*load)(const void *); void (*run)(void); void (*av_info)(AvInfo *);
    void (*set_pad)(unsigned, unsigned); Env env; Video video; uintptr_t (*screen)(void); void *(*proc)(const char *);
    unsigned w, h, last_w, last_h; float aspect; double fps, now, due, last, late, cost; bool skip, missed;
    void (*set_sound)(Sound); Sound sound; double rate; void (*set_input)(Input); Input input; Typed typed; Status status; bool asked; unsigned point; void (*set_drop)(Drop); float fresh, owed;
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

// ---- Teclado ----

// Cada tecla lleva el número que le da libretro.h. Las aprieta el hilo de la pantalla y las lee el que mueve el juego.
#define KEYS 342
#define HELD 4 // Imágenes que dura apretada, como poco: estos ordenadores miraban el teclado unas pocas veces por segundo y un toque rápido se les escapaba.
#define APART 3 // Y las que pasa suelta antes de volver a apretarse. Si no, dos toques seguidos parecerían uno.
static struct { atomic_bool used, want[KEYS], last[KEYS]; atomic_uint taps[KEYS]; unsigned seen[KEYS]; int wait[KEYS]; bool down[KEYS]; } keys;

static bool tapped(unsigned k) { return atomic_load(&keys.taps[k]) != keys.seen[k]; }
// Se llama antes de cada imagen del juego. Ningún toque se pierde: si llegan más deprisa de lo que el juego puede verlos, esperan su turno.
static void type(void) {
    if (!atomic_load(&keys.used)) return;
    bool busy = false; for (unsigned k = 1; k < KEYS && !busy; k++) busy = !atomic_load(&keys.last[k]) && (keys.down[k] || tapped(k));
    for (unsigned k = 1; k < KEYS; k++) {
        if (keys.wait[k] > 0) { keys.wait[k]--; continue; }
        const bool more = tapped(k);
        if (!keys.down[k] ? !more : !more && atomic_load(&keys.want[k])) continue;
        // La mayúscula se suelta después de la letra a la que acompaña. Si no, saldría la letra sin ella.
        if (keys.down[k] && busy && atomic_load(&keys.last[k])) continue;
        keys.down[k] = !keys.down[k]; keys.wait[k] = keys.down[k] ? HELD : APART;
        if (keys.down[k]) keys.seen[k]++;
        if (core.typed) core.typed(keys.down[k], k, k < 127 ? k : 0, 0);
    }
}

// ---- Ratón ----

// Para los ordenadores que lo llevaban y cuyo emulador solo entiende uno de verdad: lo mueve la palanca derecha, y sus botones son L2 y R2.
#define MOUSE 2
#define ANALOG 5
#define SLACK .12f // Lo que se puede mover la palanca sin que cuente: ninguna vuelve al centro del todo.
static struct { atomic_int speed; float rest[2]; } mouse;

// Los puntos que se mueve en esta imagen. Al principio va despacio, para poder afinar; lo que no llega a un punto se guarda para la siguiente.
static int16_t my_mouse(unsigned id) {
    if (id > 3) return 0;
    if (id > 1) return core.input(0, JOYPAD, 0, id == 2 ? 12 : 13) != 0;
    const float v = (float) core.input(0, ANALOG, 1, id) / 32768.f, far = fabsf(v);
    if (far < SLACK) { mouse.rest[id] = 0; return 0; }
    const float t = (far - SLACK) / (1 - SLACK), go = mouse.rest[id] + copysignf(t * (.25f + .75f * t), v) * (float) atomic_load(&mouse.speed);
    const int whole = (int) go; mouse.rest[id] = go - (float) whole; return (int16_t) whole;
}

static int16_t my_input(unsigned port, unsigned device, unsigned index, unsigned id) {
    const unsigned d = device & 0xff;
    if (d == KEYBOARD) return id < KEYS && keys.down[id];
    if (d == MOUSE && !port && atomic_load(&mouse.speed)) return my_mouse(id);
    return core.input(port, device, index, id);
}
static void my_set_input(Input i) { core.input = i; core.set_input(my_input); }

// ---- Cargas ----

typedef struct { float ratio; bool on, notice, fixed; } Rush;
static bool hasty; // Este emulador puede pedir que se corra. A los demás se les contesta lo mismo de siempre.
static struct { bool on; double cost; } rush;

static bool nothing(unsigned a, void *b) { (void) a; (void) b; return true; }

static bool my_env(unsigned cmd, void *data) {
    // El de Nintendo 64, si dibuja aparte, llama a esta función al guardar y al cargar sin mirar si se la han dado. Aquí no hay nada que hacer en ella.
    if (cmd == CLEAR_WAITS && data) { *(bool (**)(unsigned, void *)) data = nothing; return true; }
    if (cmd == SET_HW_RENDER && data) return hw_render(data);
    if (hasty && cmd == SET_RUSH) { if (data) rush.on = ((const Rush *) data)->on; return true; } // Sin datos, solo pregunta si se puede.
    if (hasty && cmd == GET_RUSH && data) { *(bool *) data = rush.on; return true; }
    if (cmd == GET_WANTED && data) { core.asked = true; *(int *) data = core.skip ? 2 : 3; return true; }
    if (cmd == SET_SOUND_STATUS) { core.status = data ? *(const Status *) data : NULL; return data != NULL; }
    if (cmd == SET_FORMAT && data) core.point = *(const int *) data == 1 ? 4 : 2; // Los bytes de cada punto.
    if (cmd == SET_KEYBOARD && data) core.typed = *(const Typed *) data;
    // Dolphin solo ofrece cambiar de disco de la forma moderna, que LibretroDroid no conoce. Empieza por lo mismo que la antigua, siete funciones.
    // Se le da una copia: LibretroDroid se queda con la dirección, y la de blueMSX deja de valer en cuanto acaba de decirlo.
    if ((cmd == SET_DISKS || cmd == SET_DISKS_EXT) && data) { static void *disks[7]; memcpy(disks, data, sizeof disks); return core.env(SET_DISKS, disks); }
    if ((cmd != SET_AV_INFO && cmd != SET_GEOMETRY) || !data) return core.env(cmd, data);
    AvInfo i = {0}; i.g = *(const Geometry *) data;
    if (cmd == SET_AV_INFO) { i = *(const AvInfo *) data; if (i.t.fps > 1) core.now = i.t.fps; if (i.t.rate > 1) core.rate = i.t.rate; }
    if (i.g.aspect <= 0 && i.g.base_h) i.g.aspect = (float) i.g.base_w / (float) i.g.base_h;
    core.aspect = i.g.aspect;
    if (core.screen && box.id && i.g.max_w * i.g.max_h <= 1 << 22) grow(i.g.max_w, i.g.max_h);
    // LibretroDroid toma el tamaño "base" como el de la imagen, y en estos emuladores es solo orientativo.
    if (core.w) { i.g.base_w = core.w; i.g.base_h = core.h; }
    return core.env(cmd, &i);
}

// Lo que va midiendo mientras se juega. Solo suma: quien lo lee resta lo de la vez anterior.
static struct { atomic_int runs, wall, heard, images, lost; } pulse; // wall, en décimas de milisegundo; heard, muestras de sonido; lost, imágenes nuevas que no se han llegado a ver.

// Lo que ha pasado entre una imagen nueva en la pantalla y la siguiente, en milisegundos: las últimas, para el panel de datos.
#define SHOWN 240
static struct { atomic_uint n; double last; float took[SHOWN]; } shown;
static int visible(void) { return atomic_load(&pulse.images) - atomic_load(&pulse.lost); }

static size_t my_sound(const int16_t *data, size_t n) { if (rush.on) return n; atomic_fetch_add(&pulse.heard, (int) n); return core.sound(data, n); }

// Algún emulador da el sonido gota a gota (Intellivision). LibretroDroid no lo recoge: solo apunta un error cada vez, y con 44.100 por segundo el juego va a un tercio y mudo.
#define DROPS 2048
static struct { int16_t data[DROPS * 2]; size_t n; } drops;
static void pour(void) { if (drops.n && core.sound) my_sound(drops.data, drops.n); drops.n = 0; }
static void my_drop(int16_t l, int16_t r) { drops.data[drops.n * 2] = l; drops.data[drops.n * 2 + 1] = r; if (++drops.n == DROPS) pour(); }
static void my_set_drop(Drop d) { (void) d; core.set_drop(my_drop); }
static void my_set_sound(Sound s) { core.sound = s; core.set_sound(my_sound); }

static bool unseen; // Solo para medir: se dibuja, pero no se lleva a la pantalla.
static atomic_int quick = 1; // Las veces que va más deprisa de lo normal, si se ha pedido desde el menú.

// Los emuladores que dibujan con el procesador entregan la imagen en su memoria, y llevarla a la gráfica cuesta. La de una vuelta que no se va a ver
// solo se copia, por si resulta ser la última: hay juegos que no vuelven a dar la misma.
static struct { void *data; size_t room, pitch; } held;
static bool hold(const void *data, unsigned w, unsigned h, size_t pitch) {
    if (!h) return false;
    const size_t n = pitch * h, last = w * (core.point ? core.point : 2); // La última fila acaba donde acaba la imagen: detrás puede no haber nada.
    if (n > held.room) { void *p = realloc(held.data, n); if (!p) return false; held.data = p; held.room = n; }
    memcpy(held.data, data, pitch * (h - 1) + (last < pitch ? last : pitch)); held.pitch = pitch; return true;
}

static void my_video(const void *data, unsigned w, unsigned h, size_t pitch) {
    if ((rush.on && core.skip) || unseen) return;
    if (data) { atomic_fetch_add(&pulse.images, 1); if (core.missed && atomic_load(&quick) == 1) atomic_fetch_add(&pulse.lost, 1); }
    if (core.skip && !core.screen && (!data || hold(data, w, h, pitch))) { if (data) { core.missed = true; core.last_w = w; core.last_h = h; } return; }
    if (!data && core.missed && !core.screen) { core.missed = false; core.video(held.data, core.last_w, core.last_h, held.pitch); return; }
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
    if (!data && core.missed && core.screen) { core.missed = false; atomic_fetch_sub(&pulse.images, 1); my_video(DRAWN, core.last_w, core.last_h, 0); return; } // No es otra imagen: es la que faltaba por enseñar.
    if (data) { core.last_w = w; core.last_h = h; }
    core.missed = data && core.skip;
    core.video(data, w, h, pitch);
}

static void my_set_env(Env e) { core.env = e; core.set_env(my_env); }
static void my_set_video(Video v) { core.video = v; core.set_video(my_video); }

static void my_av_info(AvInfo *i) {
    memset(&paint, 0, sizeof paint); memset(&box.id, 0, offsetof(__typeof__(box), with_depth)); // Se llama al estrenar pantalla: lo anterior ya no existe.
    core.av_info(i); core.fps = i->t.fps; core.rate = i->t.rate; if (core.now < 1) core.now = core.fps;
    if (i->g.aspect <= 0 && i->g.base_h) i->g.aspect = (float) i->g.base_w / (float) i->g.base_h;
    core.aspect = i->g.aspect;
}

static bool my_load(const void *game) {
    if (!core.load(game)) return false;
    for (unsigned p = 0; core.screen && core.set_pad && p < 4; p++) core.set_pad(p, JOYPAD);
    return true;
}

static double seconds(void) { struct timespec t; clock_gettime(CLOCK_MONOTONIC, &t); return (double) t.tv_sec + (double) t.tv_nsec / 1e9; }

// Una imagen del juego. Si no se va a ver, se le dice al emulador para que no la dibuje: muchos saben hacerlo, y así cuesta bastante menos.
static void turn(bool blind) {
    core.skip = blind; if (core.status) core.status(true, blind ? 0 : 100, blind);
    core.run(); pour();
}

// ---- Carrera: el juego corre todo lo que puede y se apunta lo que tarda cada imagen ----

enum { PLAY, STILL, RACE };
#define LONGEST 900
static struct { atomic_int mode; int want, done, heard, blind; double limit, start, last; float took[LONGEST]; GLsync queued[2]; } race;

// Con el dibujo se va por delante de la gráfica dos imágenes como mucho, igual que jugando. Sin esto solo se mediría el procesador.
static void queue(void) {
    if (race.queued[0]) { glClientWaitSync(race.queued[0], GL_SYNC_FLUSH_COMMANDS_BIT, 1000000000); glDeleteSync(race.queued[0]); }
    race.queued[0] = race.queued[1]; race.queued[1] = glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
}

// Va a trozos de medio segundo para que la pantalla no parezca colgada. Lo que se tarda en enseñar cada trozo también cuenta.
static void run_race(void) {
    const double until = seconds() + .5;
    if (!race.done) {
        for (int i = 0; i < 2; i++) { if (race.queued[i]) glDeleteSync(race.queued[i]); race.queued[i] = 0; } // Las de una carrera que se dejó a medias.
        race.start = race.last = seconds(); race.heard = atomic_load(&pulse.heard);
    }
    core.missed = false;
    while (race.done < race.want && atomic_load(&race.mode) == RACE) {
        unseen = race.blind < 0; turn(race.blind > 0 && race.done % (race.blind + 1) != race.blind); unseen = false; queue();
        const double t = seconds(); race.took[race.done++] = (float) (t - race.last); race.last = t;
        if (t - race.start > race.limit) race.want = race.done;
        if (t > until) break;
    }
    core.skip = false; if (race.done < race.want || atomic_load(&race.mode) != RACE) return;
    glFinish(); race.took[race.done - 1] += (float) (seconds() - race.last);
    for (int i = 0; i < 2; i++) { if (race.queued[i]) glDeleteSync(race.queued[i]); race.queued[i] = 0; }
    race.heard = atomic_load(&pulse.heard) - race.heard; atomic_store(&race.mode, STILL);
}

// El juego está cargando: tantas vueltas como quepan entre una imagen de la pantalla y la siguiente. Solo se enseña la última, y sin sonido, que sería un pitido.
#define MOST 60
static void hurry(void) {
    const double room = .7 / (core.now > 1 ? core.now : 60); int n = rush.cost > 0 ? (int) (room / rush.cost) : 4;
    if (n < 1) n = 1;
    if (n > MOST) n = MOST;
    const double start = seconds(); int i = 0;
    for (; i < n; i++) { type(); turn(i < n - 1); if (!rush.on) { i++; break; } }
    core.skip = false; const double each = (seconds() - start) / i; rush.cost += rush.cost > 0 ? (each - rush.cost) / 4 : each;
}

/*
 * Las vueltas de más, sin enseñarlas, ¿compensan? Depende de lo que falte. Si es tiempo para enseñar las imágenes, sí: el juego recupera su velocidad. Si lo que no da abasto es el procesador
 * o la gráfica, cuestan lo mismo que las otras: el juego va igual de lento y encima se ven muchas menos imágenes. Desde aquí no se sabe cuál de las dos es, porque la gráfica trabaja aparte.
 * Así que se prueba: cuando el juego no va fluido, un rato con cada tope, y se queda el que mejor va. Se repite de vez en cuando, por si ha cambiado la escena, cada vez con menos prisa.
 */
#define TOPS 3
#define SPAN .8  // Lo que dura cada rato, en segundos.
#define SETTLE .25 // Lo primero de cada rato todavía es del anterior.
static const int TOP[TOPS] = {4, 2, 1};
static struct { int top, was, trying, rest, nap, times, from[4]; double since; float worth[TOPS]; bool counting; } extra;

static void count_from(int v[4]) { v[0] = atomic_load(&pulse.runs); v[1] = atomic_load(&pulse.wall); v[2] = atomic_load(&pulse.images); v[3] = atomic_load(&pulse.lost); }

// Lo que vale ir a esta velocidad viendo esta parte de las imágenes. La velocidad pesa más, porque también se oye: la mitad de las imágenes vale como un 12 % de velocidad.
static float worth(float speed, float seen) { return (speed > 1 ? 1 : speed) - .25f * (1 - seen); }

// El tope que ya llevaba se acaba de medir. Y el que la última vez iba mucho peor solo se vuelve a probar de cada cuatro veces una: esa prueba se nota.
static bool known(int i) { return i == extra.was || (extra.times % 4 && extra.worth[i] < extra.worth[extra.was] - .15f); }

static void weigh(double now) {
    if (now - extra.since > 5) { extra.since = now; extra.counting = false; return; } // El juego ha estado parado.
    if (!extra.counting) { if (now - extra.since > SETTLE) { extra.counting = true; extra.since = now; count_from(extra.from); } return; }
    if (now - extra.since < SPAN) return;
    int v[4]; count_from(v); const float wall = (float) (v[1] - extra.from[1]) / 1e4f, images = (float) (v[2] - extra.from[2]);
    const float speed = wall > .1f ? (float) (v[0] - extra.from[0]) / (wall * (float) core.now) : 1, seen = images > 0 ? 1 - (float) (v[3] - extra.from[3]) / images : 1;
    extra.since = now; count_from(extra.from);
    if (extra.trying < 0) {
        if (speed > .97f && seen > .9f) { // Va bien. Con el tiempo se le devuelve el tope, para recuperarse de un tirón suelto.
            if (extra.top && --extra.rest < 0) { extra.top = 0; extra.rest = 0; } else if (!extra.top) { extra.nap = 8; extra.times = 0; }
            return;
        }
        if (extra.rest-- > 0 && worth(speed, seen) > extra.worth[extra.top] - .15f) return;
        extra.was = extra.top; extra.worth[extra.was] = worth(speed, seen); extra.trying = 0;
    } else { extra.worth[extra.trying] = worth(speed, seen); extra.trying++; }
    while (extra.trying < TOPS && known(extra.trying)) extra.trying++;
    if (extra.trying < TOPS) { extra.top = extra.trying; extra.counting = false; return; }
    int best = TOPS - 1; for (int i = TOPS - 2; i >= 0; i--) if (extra.worth[i] > extra.worth[best] + .02f) best = i;
    __android_log_print(ANDROID_LOG_INFO, "Cartucho", "vueltas de más: con %d, %.2f; con %d, %.2f; con %d, %.2f. Se queda %d", TOP[0], extra.worth[0], TOP[1], extra.worth[1], TOP[2], extra.worth[2], TOP[best]);
    extra.top = best; extra.trying = -1; extra.counting = false; extra.times++; extra.rest = extra.nap; if (extra.nap < 64) extra.nap *= 2;
}

// Si el juego y la pantalla no van al mismo ritmo, LibretroDroid pide por su cuenta dos vueltas cuando se retrasa, y no dice cuál se va a ver. De los retrasos ya se encarga my_run.
static unsigned (*advance)(void *);
static unsigned my_advance(void *sync) { if (advance) advance(sync); return 1; }

// LibretroDroid llama una vez por cada imagen que enseña la pantalla, al ritmo que tenía el juego al abrirse. Aquí se corrigen dos cosas:
// si el juego cambia de ritmo, se salta o se repite alguna llamada; y si la pantalla no llega a tiempo, se hace alguna de más sin pintarla,
// para que el juego y el sonido no vayan a cámara lenta.
static void my_run(void) {
    const int mode = atomic_load(&race.mode);
    if (mode != PLAY) { if (mode == RACE) run_race(); else core.video(NULL, core.last_w, core.last_h, 0); core.last = 0; core.late = 0; return; }
    const double start = seconds(), gone = start - core.last; int runs = 0;
    if (rush.on) {
        if (core.last > 0 && gone < .25) { atomic_fetch_add(&pulse.wall, (int) (gone * 1e4)); atomic_fetch_add(&pulse.runs, 1); }
        hurry(); core.last = start; core.late = 0; return;
    } const int before = visible();
    core.due += core.fps > 1 && core.now > 1 ? core.now / core.fps : 1;
    while (core.due >= .999 && runs < 3) { core.due -= 1; runs++; }
    if (core.now > 1 && core.last > 0 && gone < .25) {
        core.late += gone * core.now - runs;
        if (core.late < -1) core.late = -1;
        const int top = TOP[extra.top]; if (core.late > top) core.late = top;
        while (core.late >= 1 && runs && runs < top && core.cost < .95 / core.now) { core.late -= 1; runs++; }
        atomic_fetch_add(&pulse.wall, (int) (gone * 1e4)); atomic_fetch_add(&pulse.runs, runs);
    } else core.late = 0;
    core.last = start; if (!core.skip) core.missed = false;
    if (!runs) core.video(NULL, core.last_w, core.last_h, 0);
    // Con el juego acelerado llaman varias veces por cada imagen de la pantalla, y solo se ve la última.
    static unsigned calls; const unsigned fast = (unsigned) atomic_load(&quick); const bool shows = ++calls % fast == 0;
    for (int i = 0; i < runs; i++) {
        const int had = atomic_load(&pulse.images); const bool blind = i < runs - 1 || !shows;
        type(); const double a = seconds(); turn(blind); const bool drew = atomic_load(&pulse.images) > had;
        if (blind) core.cost += (seconds() - a - core.cost) / 8; else if (runs == 1) core.cost *= .98; // Solo se mide sin pintar.
        if (!blind) core.fresh += ((float) drew - core.fresh) / 16;
        // Al que se le dice que no dibuje no da la imagen, así que no se sabe si habría habido una nueva. Se cuenta la parte que suele haber.
        else if (fast == 1 && !drew && (core.asked || core.status) && (core.owed += core.fresh) >= 1) { core.owed -= 1; atomic_fetch_add(&pulse.images, 1); atomic_fetch_add(&pulse.lost, 1); }
    }
    if (fast == 1 && runs) weigh(start);
    core.skip = !shows; // Si aún queda otra llamada, la imagen puede esperar.
    // Hay emuladores que, si no tienen nada nuevo, no dicen nada. La imagen de una vuelta sin pintar se enseña ahora, o no se vería nunca.
    if (core.missed && !core.skip) my_video(NULL, core.last_w, core.last_h, 0);
    if (visible() <= before) return;
    // Más de un segundo es que el juego ha estado parado, no un tirón.
    const double gap = start - shown.last; shown.last = start; if (gap >= 1) return;
    const unsigned n = atomic_load(&shown.n); shown.took[n % SHOWN] = (float) (gap * 1000); atomic_store(&shown.n, n + 1);
}

static void *my_dlsym(void *lib, const char *name) {
    void *real = dlsym(lib, name); if (!real) return NULL;
#define WRAP(n, field, mine) if (!strcmp(name, n)) { *(void **) &core.field = real; return (void *) mine; }
    if (!strcmp(name, "retro_cheat_reset")) { memset(&core, 0, sizeof core); memset(&box, 0, sizeof box); memset(&keys, 0, sizeof keys); memset(&rush, 0, sizeof rush); memset(&extra, 0, sizeof extra); extra.trying = -1; extra.nap = 8; } // Es la primera que pide al cargar un emulador.
    if (!strcmp(name, "retro_set_controller_port_device")) *(void **) &core.set_pad = real;
    WRAP("retro_set_environment", set_env, my_set_env) WRAP("retro_set_video_refresh", set_video, my_set_video)
    WRAP("retro_load_game", load, my_load) WRAP("retro_run", run, my_run) WRAP("retro_get_system_av_info", av_info, my_av_info)
    WRAP("retro_set_audio_sample_batch", set_sound, my_set_sound) WRAP("retro_set_audio_sample", set_drop, my_set_drop) WRAP("retro_set_input_state", set_input, my_set_input)
    return real;
}

typedef struct { const char *name; void *to; } Swap;
static const Swap FILES[] = {
    {"open", my_open}, {"open64", my_open}, {"__open_2", my_open2}, {"openat", my_openat}, {"openat64", my_openat}, {"__openat_2", my_openat2}, {"fopen", my_fopen}, {"fopen64", my_fopen}, {0}
};
static const Swap PASSING[] = { {"tmpfile", my_tmpfile}, {"tmpfile64", my_tmpfile}, {0} };
#define ADVANCE "_ZN13libretrodroid7FPSSync13advanceFramesEv"
static const Swap SCREEN[] = { {"glClearColor", my_clear}, {"glVertexAttribPointer", my_vertices}, {"dlsym", my_dlsym}, {ADVANCE, my_advance}, {0} };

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
/*
 * Cuando un emulador falla, Android cierra la pantalla del juego y, si el proceso muere un instante antes de tiempo, también la de debajo: se acaba en el escritorio y no en Inmedroid.
 * Así que el proceso termina él solo. Android ve un proceso que ya no está, vuelve a Inmedroid y ella cuenta lo que ha pasado.
 * Hay emuladores que usan estos fallos a propósito para ir más rápido: los atienden ellos primero, y aquí solo llega lo que no es suyo.
 */
static void on_fault(int sig, siginfo_t *i, void *x) {
    (void) x; static atomic_flag once = ATOMIC_FLAG_INIT;
    if (!atomic_flag_test_and_set(&once)) {
        signal(SIGALRM, SIG_DFL); alarm(1); // Por si apuntarlo se queda atascado.
        __android_log_print(ANDROID_LOG_FATAL, "Cartucho", "el emulador ha fallado: señal %d, código %d, dirección %p", sig, i->si_code, i->si_addr);
    }
    kill(getpid(), SIGKILL);
}
/* Una sola vez, y antes de cargar el emulador: después se le quitaría a él lo suyo. */
static void watch_faults(void) {
    static bool done; if (done) return;
    done = true; struct sigaction a = {.sa_sigaction = on_fault, .sa_flags = SA_SIGINFO | SA_ONSTACK}; sigfillset(&a.sa_mask);
    const int all[] = {SIGSEGV, SIGBUS, SIGABRT, SIGILL, SIGFPE, SIGTRAP}; for (size_t i = 0; i < sizeof all / sizeof *all; i++) sigaction(all[i], &a, NULL);
}

JNIEXPORT jint JNICALL Java_app_cartucho_Puente_prepare(JNIEnv *env, jclass c) { 
    (void) env; (void) c; watch_faults();
    void *l = dlopen("liblibretrodroid.so", RTLD_NOW | RTLD_NOLOAD); if (l) *(void **) &advance = dlsym(l, ADVANCE);
    return replace("liblibretrodroid.so", SCREEN);
}

// core: nombre de la biblioteca del emulador, ya cargada. paths: los archivos huecos. Devuelve cuántas funciones se han cambiado.
JNIEXPORT jint JNICALL Java_app_cartucho_Puente_attach(JNIEnv *env, jclass c, jstring core, jobjectArray paths, jstring tmp, jboolean old) {
    if (!cls) { cls = (*env)->NewGlobalRef(env, c); ask = (*env)->GetStaticMethodID(env, c, "open", "(I)I"); }
    fakes = 0; const int count = (*env)->GetArrayLength(env, paths);
    free(fake); fake = calloc(count ? count : 1, sizeof *fake); if (!fake) return 0;
    for (int i = 0; i < count; i++) {
        jstring s = (*env)->GetObjectArrayElement(env, paths, i); const char *p = (*env)->GetStringUTFChars(env, s, NULL); struct stat st;
        if (!stat(p, &st)) { fake[i].dev = st.st_dev; fake[i].ino = st.st_ino; } else { fake[i].dev = 0; fake[i].ino = 0; }
        (*env)->ReleaseStringUTFChars(env, s, p); (*env)->DeleteLocalRef(env, s); fakes = i + 1;
    }
    const char *lib = (*env)->GetStringUTFChars(env, core, NULL);
    const int files = count ? replace(lib, FILES) : 0;
    const char *t = (*env)->GetStringUTFChars(env, tmp, NULL); snprintf(passing, sizeof passing, "%s", t); (*env)->ReleaseStringUTFChars(env, tmp, t);
    replace(lib, PASSING); older = old;
    (*env)->ReleaseStringUTFChars(env, core, lib);
    LOG("archivos %d de %d", files, count);
    return count ? files : 1;
}

// M_PURGE existe desde Android 9; en los anteriores no hace nada.
JNIEXPORT void JNICALL Java_app_cartucho_Puente_trim(JNIEnv *env, jclass c) { (void) env; (void) c; mallopt(-101, 0); }

// Para el juego en la imagen que tiene, o deja que siga.
JNIEXPORT void JNICALL Java_app_cartucho_Puente_still(JNIEnv *env, jclass c, jboolean on) { (void) env; (void) c; atomic_store(&race.mode, on ? STILL : PLAY); }

// Empieza una carrera de [count] imágenes, o las que dé tiempo en [limit] segundos. De cada [blind] más una, solo se dibuja la última. El juego tiene que estar parado.
JNIEXPORT void JNICALL Java_app_cartucho_Puente_fast(JNIEnv *env, jclass c, jint times) { (void) env; (void) c; atomic_store(&quick, times > 1 ? times : 1); }

JNIEXPORT void JNICALL Java_app_cartucho_Puente_race(JNIEnv *env, jclass c, jint count, jfloat limit, jint blind) {
    (void) env; (void) c; race.blind = blind; race.want = count < LONGEST ? count : LONGEST; race.done = 0; race.limit = limit; atomic_store(&race.mode, RACE);
}

// Las imágenes por segundo del juego, los segundos de sonido que ha hecho y lo que ha tardado cada imagen. Nada, si aún no ha terminado.
JNIEXPORT jfloatArray JNICALL Java_app_cartucho_Puente_times(JNIEnv *env, jclass c) {
    (void) c; if (atomic_load(&race.mode) != STILL) return NULL;
    const int n = race.done; const jfloat head[2] = {(jfloat) core.now, core.rate > 1 ? (jfloat) (race.heard / core.rate) : 0}; if (n < 1) return NULL;
    jfloatArray a = (*env)->NewFloatArray(env, n + 2); if (!a) return NULL;
    (*env)->SetFloatArrayRegion(env, a, 0, 2, head); (*env)->SetFloatArrayRegion(env, a, 2, n, race.took); return a;
}

// Aprieta o suelta una tecla. [last]: acompaña a otras, y se suelta la última.
JNIEXPORT void JNICALL Java_app_cartucho_Puente_rush(JNIEnv *env, jclass c, jboolean may) { (void) env; (void) c; hasty = may; }

JNIEXPORT void JNICALL Java_app_cartucho_Puente_mouse(JNIEnv *env, jclass c, jint speed) { (void) env; (void) c; atomic_store(&mouse.speed, speed); }

JNIEXPORT void JNICALL Java_app_cartucho_Puente_key(JNIEnv *env, jclass c, jint k, jboolean down, jboolean last) {
    (void) env; (void) c; if (k < 1 || k >= KEYS) return;
    atomic_store(&keys.used, true); atomic_store(&keys.last[k], last); atomic_store(&keys.want[k], down); if (down) atomic_fetch_add(&keys.taps[k], 1);
}

// Jugando: vueltas del juego, décimas de milisegundo que han pasado de verdad, ritmo del juego por mil, imágenes nuevas, las que no se han llegado a ver, muestras de sonido y cuántas hay en un segundo.
JNIEXPORT jintArray JNICALL Java_app_cartucho_Puente_pulse(JNIEnv *env, jclass c) {
    (void) c; const jint v[7] = {atomic_load(&pulse.runs), atomic_load(&pulse.wall), (jint) (core.now * 1000), atomic_load(&pulse.images), atomic_load(&pulse.lost), atomic_load(&pulse.heard), (jint) core.rate};
    jintArray a = (*env)->NewIntArray(env, 7); if (a) (*env)->SetIntArrayRegion(env, a, 0, 7, v); return a;
}

// El ancho y el alto de la imagen del juego y, de la más vieja a la más nueva, los milisegundos que se han visto las últimas [count].
JNIEXPORT jfloatArray JNICALL Java_app_cartucho_Puente_view(JNIEnv *env, jclass c, jint count) {
    (void) c; jfloat v[2 + SHOWN] = {(jfloat) core.last_w, (jfloat) core.last_h}; const unsigned end = atomic_load(&shown.n);
    unsigned n = count < 0 ? 0 : (unsigned) count; if (n > SHOWN) n = SHOWN; if (n > end) n = end;
    for (unsigned i = 0; i < n; i++) v[2 + i] = shown.took[(end - n + i) % SHOWN];
    jfloatArray a = (*env)->NewFloatArray(env, (jsize) (n + 2)); if (a) (*env)->SetFloatArrayRegion(env, a, 0, (jsize) (n + 2), v); return a;
}

JNIEXPORT jint JNI_OnLoad(JavaVM *v, void *x) { (void) x; vm = v; return JNI_VERSION_1_6; }

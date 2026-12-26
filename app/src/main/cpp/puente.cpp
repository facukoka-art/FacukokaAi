#include <jni.h>
#include <cstdlib>
#include <cstring>
#include <string>
#include "cactus.h"

static void* modelo = nullptr;
static const char* TOOLS = R"([
{"name":"flashlight_on","description":"Turn on the flashlight","parameters":{"type":"object","properties":{}}},
{"name":"flashlight_off","description":"Turn off the flashlight","parameters":{"type":"object","properties":{}}}
])";

static jbyteArray bytes(JNIEnv* e, const std::string& s) {
  jbyteArray a = e->NewByteArray(s.size());
  e->SetByteArrayRegion(a, 0, s.size(), (const jbyte*)s.data());
  return a;
}
static std::string error() {
  const char* m = cactus_last_error();
  return std::string("Error: ") + (m ? m : "desconocido");
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_ejemplo_miapp_MainActivity_preguntar(JNIEnv* e, jobject, jbyteArray datos, jstring texto) {
  if (!modelo) {
    jsize n = e->GetArrayLength(datos);
    void* buf = nullptr;
    if (posix_memalign(&buf, 64, n)) return bytes(e, "Sin memoria");
    e->GetByteArrayRegion(datos, 0, n, (jbyte*)buf);
    if (cactus_load((const unsigned char*)buf, n) < 0) { free(buf); return bytes(e, error()); }
    modelo = buf;
  }
  if (cactus_init("", TOOLS, nullptr) < 0) return bytes(e, error());
  const char* in = e->GetStringUTFChars(texto, nullptr);
  static char out[16384];
  memset(out, 0, sizeof(out));
  int r = cactus_complete(in, nullptr, 0, 128, out, sizeof(out) - 1);
  e->ReleaseStringUTFChars(texto, in);
  return bytes(e, r < 0 ? error() : std::string(out));
}

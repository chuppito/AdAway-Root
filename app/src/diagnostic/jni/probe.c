#include <jni.h>
#include <netdb.h>
#include <stdio.h>
#include <string.h>

JNIEXPORT jstring JNICALL
Java_fr_chuppito_adawayroot_Probe_lookup(JNIEnv *env, jclass cls, jstring host, jboolean ipv6) {
    const char *name = (*env)->GetStringUTFChars(env, host, NULL);
    if (!name) return NULL;
    struct addrinfo hints = {.ai_family = ipv6 ? AF_INET6 : AF_INET, .ai_socktype = SOCK_STREAM};
    struct addrinfo *list = NULL;
    int error = getaddrinfo(name, NULL, &hints, &list);
    (*env)->ReleaseStringUTFChars(env, host, name);
    char out[8192] = {0};
    if (error) {
        snprintf(out, sizeof out, "EAI %d %s", error, gai_strerror(error));
    } else {
        size_t used = 0;
        for (struct addrinfo *a = list; a; a = a->ai_next) {
            char ip[NI_MAXHOST];
            if (getnameinfo(a->ai_addr, a->ai_addrlen, ip, sizeof ip, NULL, 0, NI_NUMERICHOST)) continue;
            if (used + strlen(ip) + 2 >= sizeof out) {
                strcpy(out, "EAI result too long");
                break;
            }
            used += snprintf(out + used, sizeof out - used, "%s%s", used ? " " : "", ip);
        }
        freeaddrinfo(list);
    }
    return (*env)->NewStringUTF(env, out);
}

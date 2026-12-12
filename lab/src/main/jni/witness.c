#include <jni.h>
#include <netdb.h>
#include <stdio.h>
JNIEXPORT jstring JNICALL Java_fr_chuppito_lab_Client_address(JNIEnv* env,jclass clazz,jboolean v6) {
    struct addrinfo hint={.ai_family=v6?AF_INET6:AF_INET,.ai_socktype=SOCK_STREAM},*result=NULL;
    char value[NI_MAXHOST]={0};
    int e=getaddrinfo("localhost",NULL,&hint,&result);
    if(!e) {
        e=getnameinfo(result->ai_addr,result->ai_addrlen,value,sizeof value,NULL,0,NI_NUMERICHOST);
        freeaddrinfo(result);
    }
    if(e) snprintf(value,sizeof value,"EAI=%d",e);
    return (*env)->NewStringUTF(env,value);
}

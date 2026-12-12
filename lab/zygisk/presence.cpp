#include <sys/types.h>
#include <sys/stat.h>
#include <fcntl.h>
#include <time.h>
#include <unistd.h>
#include <android/log.h>
#include "include/zygisk.hpp"
#include "policy.hpp"

namespace {
class LabPresence final : public zygisk::ModuleBase {
    zygisk::Api *api=nullptr;
    JNIEnv *env=nullptr;
    lab::Target target{};
    lab::Session session{};
    unsigned expected=0;

    bool ascii(jstring value,char (&out)[64]) {
        if(!value || env->ExceptionCheck()) return false;
        auto n=env->GetStringLength(value);
        if(n<1 || n>=64 || env->GetStringUTFLength(value)!=n) return false;
        env->GetStringUTFRegion(value,0,n,out);
        return !env->ExceptionCheck();
    }
public:
    void onLoad(zygisk::Api *a,JNIEnv *e) override {
        api=a; env=e;
    }
    void preServerSpecialize(zygisk::ServerSpecializeArgs *) override {
        api->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
    }
    void preAppSpecialize(zygisk::AppSpecializeArgs *args) override {
        api->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
        expected=0;
        if(!args || args->uid<10000 || args->uid>19999 ||
           (args->is_child_zygote && *args->is_child_zygote)) return;
        char name[64]={}, path[64]={};
        if(!ascii(args->nice_name,name) || strncmp(name,"fr.chuppito.lab.",16) ||
           !ascii(args->app_data_dir,path)) return;
        target=lab::match(name,path);
        if(!target.app) return;
        const int dir=api->getModuleDir();
        if(dir<0) return;
        int fd=openat(dir,"session",O_RDONLY|O_CLOEXEC|O_NOFOLLOW|O_NONBLOCK);
        close(dir);
        if(fd<0) return;
        struct stat st{};
        char line[26]={};
        bool valid=fstat(fd,&st)==0 && S_ISREG(st.st_mode) && st.st_uid==0 &&
            !(st.st_mode&0022) && st.st_size==25 && read(fd,line,25)==25;
        close(fd);
        struct timespec boot{};
        if(!valid || clock_gettime(CLOCK_BOOTTIME,&boot)!=0) return;
        if(lab::eligible(session,line,target,args->uid,time(nullptr),boot.tv_sec))
            expected=args->uid;
    }
    void postAppSpecialize(const zygisk::AppSpecializeArgs *) override {
        if(!expected || getuid()!=expected || geteuid()!=expected) return;
        __android_log_print(ANDROID_LOG_INFO,"AwrLab4",
            "v4 %u %c %c %c %u %d",session.start,session.mode,target.app,
            target.worker?'W':'M',expected,getpid());
        expected=0;
    }
};
}
REGISTER_ZYGISK_MODULE(LabPresence)

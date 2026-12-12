#pragma once
#include <string.h>
#include <stdio.h>
#include <stdint.h>

namespace lab {
struct Target { char app=0; bool worker=false; };
inline Target match(const char *process, const char *path) {
    if (!process || !path) return {};
    if (!strcmp(path,"/data/user/0/fr.chuppito.lab.first") || !strcmp(path,"/data/data/fr.chuppito.lab.first")) {
        if (!strcmp(process,"fr.chuppito.lab.first")) return {'A',false};
        if (!strcmp(process,"fr.chuppito.lab.first:worker")) return {'A',true};
    }
    if (!strcmp(path,"/data/user/0/fr.chuppito.lab.second") || !strcmp(path,"/data/data/fr.chuppito.lab.second")) {
        if (!strcmp(process,"fr.chuppito.lab.second")) return {'B',false};
        if (!strcmp(process,"fr.chuppito.lab.second:worker")) return {'B',true};
    }
    return {};
}
struct Session { char mode=0; unsigned a=0,b=0,start=0; };
inline bool eligible(Session &s,const char *line,Target t,unsigned uid,int64_t now,int64_t uptime) {
    if (!line || strlen(line)!=25 || line[24]!='\n' || line[1]!=' ' || line[7]!=' ' || line[13]!=' ') return false;
    for(int i=2;i<24;i++) if(i!=7 && i!=13 && (line[i]<'0'||line[i]>'9')) return false;
    if (line[14]>'3' || sscanf(line,"%c %5u %5u %10u",&s.mode,&s.a,&s.b,&s.start)!=4) return false;
    if(s.a<10000 || s.a>19999 || s.b<10000 || s.b>19999 || s.a==s.b) return false;
    const auto age=now-s.start;
    if(age<0 || age>=600 || age>=uptime) return false;
    if(t.app=='A') return uid==s.a && (s.mode=='C'||s.mode=='S');
    return t.app=='B' && uid==s.b && s.mode=='C';
}
}

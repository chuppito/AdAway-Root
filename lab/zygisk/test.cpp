#include "policy.hpp"
#include <assert.h>

int main() {
    int cases=0;
    const auto a=lab::match("fr.chuppito.lab.first","/data/user/0/fr.chuppito.lab.first");
    const auto b=lab::match("fr.chuppito.lab.second:worker","/data/data/fr.chuppito.lab.second");
    assert(a.app=='A'&&!a.worker && b.app=='B'&&b.worker);
    assert(!lab::match(nullptr,nullptr).app);
    assert(!lab::match("fr.chuppito.lab.first:other","/data/data/fr.chuppito.lab.first").app);
    assert(!lab::match("fr.chuppito.lab.first","/data/user/10/fr.chuppito.lab.first").app);
    assert(!lab::match("fr.chuppito.lab.first","/data/user/0/fr.chuppito.lab.second").app);
    assert(!lab::match("other","/data/data/other").app);
    for(char mode : "CSX") for(char app : "ABX") for(int worker=0;worker<2;worker++)
        for(unsigned uid=9999;uid<=20000;uid++){
            char line[32]={};
            snprintf(line,sizeof line,"%c 10235 10236 1800000000\n",mode);
            lab::Session s{};
            const bool result=lab::eligible(s,line,{app,worker!=0},uid,1800000001,500);
            bool pass=(mode=='C' && app=='B' && uid==10236) ||
                ((mode=='C'||mode=='S')&&app=='A'&&uid==10235);
            assert(result==pass);
            cases++;
        }
    lab::Session s{};
    auto accepts=[&](const char* l,int age,int up){
        return lab::eligible(s,l,a,10235,1800000000LL+age,up);
    };
    const char* c="C 10235 10236 1800000000\n";
    assert(accepts(c,599,600));
    assert(!accepts(c,600,700));
    assert(!accepts(c,-1,700));
    assert(!accepts(c,300,150));
    assert(!accepts("",0,700));
    assert(!accepts("S 10235 10235 1800000000\n",0,700));
    assert(!accepts("S 10235 10236 1800000000\nx",0,700));
    assert(!accepts("S 10235 10236 180000000x\n",0,700));
    printf("PASS %d policy combinations + paths and expiry\n",cases);
}

#define _GNU_SOURCE
#include <stdio.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <setjmp.h>
#include <sys/mman.h>
#include <assert.h>

typedef uint16_t W;
typedef uint32_t D;
typedef void *H;
#define MS __attribute__((ms_abi))
#define WMAX 32768
static jmp_buf ctx;
static int scenario, exit_code, wrote, launched, deleted, messages;
static const unsigned char *jar;
static size_t jar_len;
static char selected[4096];
static D wide(W *dst, const char *src, D cap) {
    D n=strlen(src); if(n>=cap) return n+1;
    for(D i=0;i<=n;++i) dst[i]=(unsigned char)src[i];
    return n;
}
static void narrow(char *dst, const W *src, size_t cap) {
    size_t i=0; for(;src[i] && i+1<cap;++i) dst[i]=(char)src[i]; dst[i]=0;
}
static D MS module(H h,W *dst,D cap){(void)h; return wide(dst,"C:\\apps\\EntretienClinique.exe",cap);}
static D MS env(const W *name,W *dst,D cap){
    char n[32]; narrow(n,name,sizeof(n));
    if(!strcmp(n,"JAVA_HOME") && scenario==1) return wide(dst,"C:\\Program Files\\Adoptium\\jdk-21",cap);
    if(!strcmp(n,"PATH") && scenario==2) return wide(dst,".;relative;C:\\Tools\\Java\\bin;C:\\Windows",cap);
    return 0;
}
static D MS attrs(const W *path){
    char p[4096];narrow(p,path,sizeof(p));
    if(scenario==0 && !strcmp(p,"C:\\apps\\runtime\\bin\\javaw.exe")) return 0x80;
    if(scenario==1 && !strcmp(p,"C:\\Program Files\\Adoptium\\jdk-21\\bin\\javaw.exe")) return 0x80;
    if((scenario==2||scenario==4) && !strcmp(p,"C:\\Tools\\Java\\bin\\javaw.exe")) return 0x80;
    if(scenario==4 && !strcmp(p,"C:\\apps\\runtime\\bin\\javaw.exe")) return 0x80;
    return UINT32_MAX;
}
static D MS tmp(D cap,W *dst){ return wide(dst,"C:\\Users\\Test\\AppData\\Local\\Temp\\",cap);}
static unsigned MS mocktmpfile(const W* p,const W* prefix,unsigned u,W *dst){(void)p;(void)prefix;(void)u;wide(dst,"C:\\Users\\Test\\AppData\\Local\\Temp\\ECF12.tmp",WMAX);return 1;}
static H MS create(const W *file,D access,D share,H security,D mode,D attrs,H templ){
    (void)share;(void)security;(void)attrs;(void)templ;
    char p[1024]; narrow(p,file,sizeof(p)); assert(strstr(p,"ECF12.tmp"));
    assert(access==0x40000000 && mode==3); return (H)1;
}
static int MS writefile(H h,const void *data,D n,D *out,H ov){(void)ov; assert(h==(H)1);assert(n==jar_len&&memcmp(data,jar,n)==0); *out=n;wrote++;return 1;}
static int MS closehandle(H h){assert(h==(H)1||h==(H)2||h==(H)3);return 1;}
static int MS deletefile(const W *file){char p[1024];narrow(p,file,sizeof(p));assert(strstr(p,"ECF12.tmp"));++deleted;return 1;}
static int MS createprocess(const W* app,W* cmd,H a,H b,int inherit,D flags,H env,const W* cwd,void *si,void *pi){
    (void)a;(void)b;(void)inherit;(void)flags;(void)env;(void)cwd;
    char command[8192];narrow(selected,app,sizeof(selected));narrow(command,cmd,sizeof(command));
    char expected[8192];snprintf(expected,sizeof(expected),"\"%s\" -jar \"C:\\Users\\Test\\AppData\\Local\\Temp\\ECF12.tmp\"",selected);
    assert(!strcmp(command,expected));assert(*(D*)si==104);
    ++launched;
    if(scenario==4)return 0;
    ((H*)pi)[0]=(H)2;((H*)pi)[1]=(H)3;return 1;
}
static D MS wait(H h,D ms){assert(h==(H)2&&ms==UINT32_MAX);return 0;}
static int MS status(H h,D *out){assert(h==(H)2);*out=0;return 1;}
static void MS quit(D code){exit_code=code;longjmp(ctx,1);}
static int MS msg(H h,const W *text,const W *title,unsigned flags){(void)h;(void)text;(void)title;(void)flags;++messages;return 1;}
static void* function(const char *n){
#define F(x,y) if(!strcmp(n,x))return (void*)y
 F("GetModuleFileNameW",module); F("GetEnvironmentVariableW",env);F("GetFileAttributesW",attrs);
 F("GetTempPathW",tmp);F("GetTempFileNameW",mocktmpfile);F("CreateFileW",create);F("WriteFile",writefile);
 F("CloseHandle",closehandle);F("DeleteFileW",deletefile);F("CreateProcessW",createprocess);
 F("WaitForSingleObject",wait);F("GetExitCodeProcess",status);F("ExitProcess",quit);F("MessageBoxW",msg);
 abort();
}
static unsigned char *readall(const char *name,size_t *n){
    FILE *f=fopen(name,"rb");assert(f);fseek(f,0,SEEK_END);*n=ftell(f);rewind(f);
    unsigned char *b=malloc(*n);assert(fread(b,1,*n,f)==*n);fclose(f);return b;
}
static uint16_t u16(const void *p){uint16_t v;memcpy(&v,p,2);return v;}
static D u32(const void *p){D v;memcpy(&v,p,4);return v;}
static uint64_t u64(const void *p){uint64_t v;memcpy(&v,p,8);return v;}
static void run(const unsigned char *exe,size_t length,int s){
    scenario=s; exit_code=-1;wrote=launched=deleted=messages=0;selected[0]=0;
    const unsigned char *pe=exe+u32(exe+0x3c),*coff=pe+4,*opt=coff+20,*sections=opt+u16(coff+16);
    D size=u32(opt+56), entry=u32(opt+16);uint64_t base=u64(opt+24);
    unsigned char *img=mmap(NULL,size,PROT_READ|PROT_WRITE|PROT_EXEC,MAP_PRIVATE|MAP_ANONYMOUS,-1,0);assert(img!=MAP_FAILED);
    memcpy(img,exe,u32(opt+60));
    for(unsigned i=0;i<u16(coff+2);++i){
        const unsigned char *sec=sections+40*i;
        D rva=u32(sec+12),rawsize=u32(sec+16),rawptr=u32(sec+20);
        assert(rva+rawsize<=size && rawptr+rawsize<=length);
        if(rawsize)memcpy(img+rva,exe+rawptr,rawsize);
    }
    unsigned char *rel=img+u32(opt+112+5*8);
    D page=u32(rel),block=u32(rel+4);
    for(D i=8;i<block;i+=2){
        uint16_t ent=u16(rel+i);
        if((ent>>12)==10){unsigned char *v=img+page+(ent&0xfff);uint64_t relocated=u64(v)+(uint64_t)img-base;memcpy(v,&relocated,8);}
    }
    unsigned char *desc=img+u32(opt+112+8);
    while(u32(desc)){
        uint64_t *lookup=(uint64_t*)(img+u32(desc)), *iat=(uint64_t*)(img+u32(desc+16));
        for(unsigned j=0;lookup[j];++j)iat[j]=(uint64_t)function((const char*)(img+lookup[j]+2));
        desc+=20;
    }
    if(!setjmp(ctx)) { ((void (MS *)(void))(img+entry))(); abort(); }
    if(s<=2){assert(exit_code==0&&wrote==1&&launched==1&&deleted==1&&messages==0);}
    if(s==3){assert(exit_code==1&&wrote==0&&launched==0&&deleted==0&&messages==1);}
    if(s==4){assert(exit_code==1&&wrote==1&&launched==1&&deleted==1&&messages==1);}
    printf("Scenario %d passed (%s)\n",s,selected[0]?selected:"Java missing");
    munmap(img,size);
}
int main(void){
    size_t n; unsigned char *exe=readall("../EntretienClinique.exe",&n);
    jar=readall("../EntretienClinique.jar",&jar_len);
    for(int s=0;s<5;++s) run(exe,n,s);
    return 0;
}

/* Windows x64 launcher for the original Java Swing app. No external CRT. */
typedef unsigned short WCHAR;
typedef unsigned int DWORD;
typedef int BOOL;
typedef void *HANDLE;
typedef void *PTR;
#define WMAX 32768
#define INVALID_HANDLE ((HANDLE)(unsigned long long)-1)
#define INVALID_ATTRIBUTES ((DWORD)-1)
#define DIRECTORY_ATTRIBUTE 0x10

typedef struct {
    DWORD cb; WCHAR *reserved, *desktop, *title;
    DWORD x,y,xSize,ySize,xChars,yChars,fill,flags;
    unsigned short showWindow, reserved2;
    unsigned char *reserved3;
    HANDLE stdInput,stdOutput,stdError;
} STARTUPINFO;
typedef struct { HANDLE process, thread; DWORD processId, threadId; } PROCESSINFO;

#define API __attribute__((ms_abi))
#define IMPORT(ret, name, args) extern ret (API *__imp_##name) args __attribute__((visibility("hidden")))
IMPORT(DWORD, GetModuleFileNameW, (HANDLE,WCHAR*,DWORD));
IMPORT(DWORD, GetEnvironmentVariableW, (const WCHAR*,WCHAR*,DWORD));
IMPORT(DWORD, GetFileAttributesW, (const WCHAR*));
IMPORT(DWORD, GetTempPathW, (DWORD,WCHAR*));
IMPORT(unsigned int, GetTempFileNameW, (const WCHAR*,const WCHAR*,unsigned int,WCHAR*));
IMPORT(HANDLE, CreateFileW, (const WCHAR*,DWORD,DWORD,PTR,DWORD,DWORD,HANDLE));
IMPORT(BOOL, WriteFile, (HANDLE,const void*,DWORD,DWORD*,PTR));
IMPORT(BOOL, CloseHandle, (HANDLE));
IMPORT(BOOL, DeleteFileW, (const WCHAR*));
IMPORT(BOOL, CreateProcessW, (const WCHAR*,WCHAR*,PTR,PTR,BOOL,DWORD,PTR,const WCHAR*,STARTUPINFO*,PROCESSINFO*));
IMPORT(DWORD, WaitForSingleObject, (HANDLE,DWORD));
IMPORT(BOOL, GetExitCodeProcess, (HANDLE,DWORD*));
IMPORT(void, ExitProcess, (DWORD));
IMPORT(int, MessageBoxW, (HANDLE,const WCHAR*,const WCHAR*,unsigned int));

#include "jar.h"
static WCHAR java_path[WMAX], env[WMAX], temp_dir[WMAX], temp_file[WMAX], command[WMAX];
static STARTUPINFO startup;
static PROCESSINFO process;
__attribute__((used)) void *relocation_anchor = &relocation_anchor;
static unsigned len(const WCHAR *s){ unsigned n=0; while(s[n]) ++n; return n; }
static BOOL set_range(WCHAR *dst, const WCHAR *src, unsigned n){
    if(n>=WMAX) return 0;
    for(unsigned i=0;i<n;++i) dst[i]=src[i];
    dst[n]=0; return 1;
}
static BOOL append(WCHAR *dst,const WCHAR *s){
    unsigned n=len(dst), m=len(s);
    if(n+m>=WMAX) return 0;
    return set_range(dst+n,s,m);
}
static BOOL absolute(const WCHAR *s,unsigned n){
    if(n>=3 && s[1]==':' && (s[2]=='\\'||s[2]=='/')) return 1;
    return n>=2 && s[0]=='\\' && s[1]=='\\';
}
static BOOL regular(const WCHAR *s){
    DWORD a=__imp_GetFileAttributesW(s);
    return a!=INVALID_ATTRIBUTES && !(a&DIRECTORY_ATTRIBUTE);
}
static BOOL candidate(const WCHAR *prefix,unsigned n,const WCHAR *suffix){
    if(!absolute(prefix,n) || !set_range(java_path,prefix,n)) return 0;
    if(n>0 && java_path[n-1]!='\\' && java_path[n-1]!='/') {
        if(!append(java_path,L"\\")) return 0;
    }
    return append(java_path,suffix) && regular(java_path);
}
static BOOL locate_java(void){
    // Optional portable runtime placed beside the EXE.
    DWORD n=__imp_GetModuleFileNameW(0,env,WMAX);
    if(n && n<WMAX){
        unsigned i=n;
        while(i && env[i-1]!='\\' && env[i-1]!='/') --i;
        if(i && candidate(env,i,L"runtime\\bin\\javaw.exe")) return 1;
    }
    n=__imp_GetEnvironmentVariableW(L"JAVA_HOME",env,WMAX);
    if(n && n<WMAX){
        unsigned a=0,b=n;
        if(b>1 && env[0]=='"' && env[b-1]=='"'){++a;--b;}
        if(candidate(env+a,b-a,L"bin\\javaw.exe")) return 1;
    }
    // Only absolute PATH entries are used, not the current directory.
    n=__imp_GetEnvironmentVariableW(L"PATH",env,WMAX);
    if(n && n<WMAX){
        unsigned i=0;
        while(i<n){
            unsigned a=i,b; BOOL quoted=0;
            while(i<n && (env[i]!=';' || quoted)){
                if(env[i]=='"') quoted=!quoted;
                ++i;
            }
            b=i; if(i<n) ++i;
            while(a<b && (env[a]==' ' || env[a]=='\t')) ++a;
            while(b>a && (env[b-1]==' ' || env[b-1]=='\t')) --b;
            if(b>a+1 && env[a]=='"' && env[b-1]=='"'){++a;--b;}
            if(b>a && candidate(env+a,b-a,L"javaw.exe")) return 1;
        }
    }
    return 0;
}
static void message(const WCHAR *text){
    __imp_MessageBoxW(0,text,L"Entretien clinique",0x10);
}
static void fail(const WCHAR *text){
    message(text); __imp_ExitProcess(1);
    for(;;){}
}
void API entry(void){
    if(!locate_java())
        fail(L"Java 17 ou sup\u00e9rieur est requis.\n\n"
             L"Installez un JDK ou JRE avec javaw.exe dans PATH, configurez JAVA_HOME, "
             L"ou placez un runtime Java dans le dossier runtime à côté de cette application.");
    DWORD n=__imp_GetTempPathW(WMAX,temp_dir);
    if(n==0||n>=WMAX||!__imp_GetTempFileNameW(temp_dir,L"ECF",0,temp_file))
        fail(L"Impossible de cr\u00e9er le fichier temporaire de l'application.");
    HANDLE h=__imp_CreateFileW(temp_file,0x40000000,0,0,3,0x100,0);
    if(h==INVALID_HANDLE){
        __imp_DeleteFileW(temp_file);
        fail(L"Impossible d'ouvrir le fichier temporaire de l'application.");
    }
    DWORD written=0;
    BOOL ok=__imp_WriteFile(h,jar_data,(DWORD)sizeof(jar_data),&written,0);
    __imp_CloseHandle(h);
    if(!ok||written!=sizeof(jar_data)){
        __imp_DeleteFileW(temp_file);
        fail(L"Impossible d'extraire l'application Java.");
    }
    command[0]=0;
    if(!append(command,L"\"") || !append(command,java_path) ||
       !append(command,L"\" -jar \"") || !append(command,temp_file) || !append(command,L"\"")){
        __imp_DeleteFileW(temp_file);
        fail(L"Le chemin de l'application est trop long.");
    }
    startup.cb=sizeof(startup);
    // Launch javaw with an explicit absolute executable path; no shell or console.
    if(!__imp_CreateProcessW(java_path,command,0,0,0,0,0,0,&startup,&process)){
        __imp_DeleteFileW(temp_file);
        fail(L"Impossible de d\u00e9marrer Java. V\u00e9rifiez que Java 17 ou sup\u00e9rieur est install\u00e9.");
    }
    __imp_CloseHandle(process.thread);
    DWORD wait=__imp_WaitForSingleObject(process.process,0xFFFFFFFF);
    DWORD status=1;
    if(wait==0) __imp_GetExitCodeProcess(process.process,&status);
    __imp_CloseHandle(process.process);
    __imp_DeleteFileW(temp_file);
    if(status!=0) message(L"L'application s'est termin\u00e9e avec une erreur. "
                          L"V\u00e9rifiez que Java 17 ou sup\u00e9rieur est install\u00e9.");
    __imp_ExitProcess(status);
    for(;;){}
}

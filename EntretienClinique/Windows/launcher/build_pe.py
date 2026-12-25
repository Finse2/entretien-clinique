"""Link the freestanding x64 launcher and wrap it as a Windows PE32+ GUI image."""
from pathlib import Path
import struct as s, subprocess, hashlib, zipfile
BASE=0x140000000
IDATA=0x100000
RELOC=0x101000
GROUPS=[
 ("KERNEL32.dll",["GetModuleFileNameW","GetEnvironmentVariableW","GetFileAttributesW","GetTempPathW","GetTempFileNameW","CreateFileW","WriteFile","CloseHandle","DeleteFileW","CreateProcessW","WaitForSingleObject","GetExitCodeProcess","ExitProcess"]),
 ("USER32.dll",["MessageBoxW"])
]
def align(n,a): return (n+a-1)&~(a-1)
def pack_at(buf,off,fmt,*v): s.pack_into("<"+fmt,buf,off,*v)
def blob(buf,data,alignment=1):
    while len(buf)%alignment: buf.append(0)
    off=len(buf); buf.extend(data); return off

# IMAGE_IMPORT_DESCRIPTOR array, followed by all IATs, all ILTs and names.
idata=bytearray(20*(len(GROUPS)+1))
iat_start=align(len(idata),8)
iat_offsets=[blob(idata,b'\0'*(8*(len(names)+1)),8) for _,names in GROUPS]
iat_end=len(idata)
ilt_offsets=[blob(idata,b'\0'*(8*(len(names)+1)),8) for _,names in GROUPS]
symbols=[]
for i,(dll,names) in enumerate(GROUPS):
    dlloff=blob(idata,dll.encode()+b'\0')
    pack_at(idata,20*i,"IIIII",IDATA+ilt_offsets[i],0,0,IDATA+dlloff,IDATA+iat_offsets[i])
    for j,name in enumerate(names):
        off=blob(idata,b'\0\0'+name.encode()+b'\0',2)
        pack_at(idata,iat_offsets[i]+8*j,"Q",IDATA+off)
        pack_at(idata,ilt_offsets[i]+8*j,"Q",IDATA+off)
        symbols.append(f"__imp_{name} = 0x{BASE+IDATA+iat_offsets[i]+8*j:x};")
assert len(idata)<0x1000

Path("launcher.ld").write_text("""
ENTRY(entry)
SECTIONS {
  . = 0x140001000;
  .text : { *(.text .text.*) }
  . = ALIGN(0x1000);
  .rdata : { *(.rodata .rodata.*) }
  . = ALIGN(0x1000);
  .data : { *(.data .data.*) *(.got .got.*) }
  . = ALIGN(0x1000);
  .bss (NOLOAD) : { *(.bss .bss.*) *(COMMON) }
  /DISCARD/ : { *(.comment) *(.note*) *(.eh_frame*) }
}
"""+"\n".join(symbols)+"\n")
subprocess.run(["ld","-T","launcher.ld","-o","launcher.elf","launcher.o"],check=True)
elf=Path("launcher.elf").read_bytes()
assert elf[:6]==b"\x7fELF\x02\x01"
entry=s.unpack_from("<Q",elf,24)[0]-BASE
shoff=s.unpack_from("<Q",elf,40)[0]
entsize,num,strindex=s.unpack_from("<HHH",elf,58)
sh=[s.unpack_from("<IIQQQQIIQQ",elf,shoff+i*entsize) for i in range(num)]
strsec=sh[strindex]
names=elf[strsec[4]:strsec[4]+strsec[5]]
def name_at(i): return names[i:names.index(0,i)].decode()
sections=[]
for h in sh:
    name=name_at(h[0])
    if name not in {".text",".rdata",".data",".bss"}: continue
    rva=h[3]-BASE; length=h[5]
    if not length: continue
    content=b"" if h[1]==8 else elf[h[4]:h[4]+length]
    flags={".text":0x60000020,".rdata":0x40000040,".data":0xc0000040,".bss":0xc0000080}[name]
    sections.append((name,rva,length,content,flags))
assert max(rva+size for _,rva,size,_,_ in sections)<IDATA
# A genuine DIR64 relocation for our one absolute initialized pointer enables ASLR.
symline=next(x for x in subprocess.check_output(["nm","launcher.elf"],text=True).splitlines() if x.endswith(" relocation_anchor"))
anchor=int(symline.split()[0],16)-BASE
reloc=s.pack("<IIHH",anchor&~0xfff,12,0xa000|(anchor&0xfff),0)
sections += [(".idata",IDATA,len(idata),bytes(idata),0xc0000040),(".reloc",RELOC,len(reloc),reloc,0x42000040)]
sections.sort(key=lambda i:i[1])
# Standard DOS header, COFF header, PE32+ optional header, section table.
dos=bytearray(0x80)
dos[:2]=b"MZ"
pack_at(dos,0x3c,"I",0x80)
header_size=align(len(dos)+4+20+240+40*len(sections),0x200)
size_of_image=align(max(rva+size for _,rva,size,_,_ in sections),0x1000)
code_size=sum(align(len(data),0x200) for name,_,_,data,_ in sections if name==".text")
init_size=sum(align(len(data),0x200) for name,_,_,data,_ in sections if name!=".text")
bss_size=sum(size for name,_,size,_,_ in sections if name==".bss")
coff=s.pack("<HHIIIHH",0x8664,len(sections),0,0,0,240,0x22)
opt=bytearray(240)
pack_at(opt,0,"HBBIIIIIQ",0x20b,1,0,code_size,init_size,bss_size,entry,0x1000,BASE)
pack_at(opt,32,"IIHHHHHHIIIIHH",0x1000,0x200,6,0,0,0,6,0,0,size_of_image,header_size,0,2,0x8160)
pack_at(opt,72,"QQQQII",0x100000,0x1000,0x100000,0x1000,0,16)
for idx,rva,size in [(1,IDATA,20*(len(GROUPS)+1)),(5,RELOC,len(reloc)),(12,IDATA+iat_start,iat_end-iat_start)]:
    pack_at(opt,112+8*idx,"II",rva,size)
sect_table=bytearray()
data_bytes=bytearray()
ptr=header_size
for name,rva,vsize,data,flags in sections:
    rawsize=align(len(data),0x200)
    sect_table.extend(s.pack("<8sIIIIIIHHI",name.encode().ljust(8,b'\0'),vsize,rva,rawsize,ptr if rawsize else 0,0,0,0,0,flags))
    data_bytes.extend(data.ljust(rawsize,b'\0'))
    ptr+=rawsize
headers=bytes(dos)+b"PE\0\0"+coff+opt+sect_table
exe=headers.ljust(header_size,b'\0')+data_bytes
Path("../EntretienClinique.exe").write_bytes(exe)
jar=Path("../EntretienClinique.jar").read_bytes()
assert exe.count(jar)==1
with zipfile.ZipFile("../EntretienClinique.jar") as z:
    assert z.testzip() is None
print("Windows x64 GUI PE built:",len(exe),"bytes")
print("JAR SHA-256:",hashlib.sha256(jar).hexdigest())
print("Embedded JAR offset:",exe.index(jar))
print("PE entry point RVA:",hex(entry))

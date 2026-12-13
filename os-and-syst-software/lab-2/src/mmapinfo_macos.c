#include <mach/mach.h>
#include <mach/mach_vm.h>
#include <stdio.h>
#include <inttypes.h>
#include <unistd.h>
#include <stdlib.h>

int global_init = 42;
int global_uninit;

int main(void) {
    int local = 7;
    void *heap = malloc(100);
    mach_vm_address_t addr; mach_vm_size_t size; vm_region_basic_info_data_64_t info;
    mach_port_t obj; mach_msg_type_number_t cnt = VM_REGION_BASIC_INFO_COUNT_64;
    vm_region_flavor_t flav = VM_REGION_BASIC_INFO_64;

    struct { const char *nm; uint64_t a; } probes[] = {
        {"main",         (uint64_t)(uintptr_t)main},
        {"global_init",  (uint64_t)(uintptr_t)&global_init},
        {"global_uninit",(uint64_t)(uintptr_t)&global_uninit},
        {"heap",         (uint64_t)(uintptr_t)heap},
        {"stack",        (uint64_t)(uintptr_t)&local},
    };
    printf("%-14s %-18s %-18s %-10s %s\n","segment","address","region_start","size","prot");
    for (unsigned i=0;i<5;i++){
        addr = probes[i].a;
        kern_return_t kr = mach_vm_region(mach_task_self(), &addr, &size, flav,
              (vm_region_info_t)&info, &cnt, &obj);
        if (kr != KERN_SUCCESS) { printf("%-14s 0x%012" PRIx64 "  (region lookup failed %d)\n", probes[i].nm, probes[i].a, kr); continue; }
        char p[4]="---";
        if (info.protection & VM_PROT_READ) p[0]='r';
        if (info.protection & VM_PROT_WRITE) p[1]='w';
        if (info.protection & VM_PROT_EXECUTE) p[2]='x';
        printf("%-14s 0x%012" PRIx64 " 0x%012" PRIx64 " %8lluK %s\n",
               probes[i].nm, probes[i].a, (unsigned long long)addr, (unsigned long long)(size/1024), p);
    }
    printf("\nPID: %d — pausing, inspect with: vmmap %d | grep -E 'STACK|MALLOC|__TEXT'\n", getpid(), getpid());
    fflush(stdout);
    sleep(6);
    free(heap);
    return 0;
}

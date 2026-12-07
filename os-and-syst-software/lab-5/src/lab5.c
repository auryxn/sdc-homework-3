/*
 * Лабораторная работа №5 — Процессы и сигналы
 *
 * Демонстрация fork(), exec(), wait() и сигналов.
 * Сборка: gcc -g -O0 -Wall lab5.c -o lab5
 * Запуск:  ./lab5 {fork|exec|status|signal|zombie}
 */

#define _POSIX_C_SOURCE 200809L

#include <errno.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/types.h>
#include <sys/wait.h>
#include <unistd.h>

static volatile sig_atomic_t sigint_count = 0;
static volatile sig_atomic_t sigterm_seen = 0;

static void on_sigint(int sig)
{
    (void)sig;
    sigint_count++;
}

static void on_sigterm(int sig)
{
    (void)sig;
    sigterm_seen = 1;
}

static void install_handler(int signo, void (*handler)(int))
{
    struct sigaction sa;
    memset(&sa, 0, sizeof(sa));
    sa.sa_handler = handler;
    sigemptyset(&sa.sa_mask);
    sa.sa_flags = 0;              /* без SA_RESTART: системные вызовы прерываются */
    if (sigaction(signo, &sa, NULL) == -1) {
        perror("sigaction");
        exit(1);
    }
}

/* ------------------------------------------------------------------ */
/* 1. fork(): родитель и ребёнок                                      */
/* ------------------------------------------------------------------ */
static void demo_fork(void)
{
    printf("До fork(): pid=%d\n", (int)getpid());
    fflush(stdout);          /* иначе буфер stdout скопируется в ребёнка */

    pid_t pid = fork();
    if (pid == -1) {
        perror("fork");
        exit(1);
    }

    if (pid == 0) {
        /* ветка ребёнка: fork вернул 0 */
        printf("  [ребёнок] pid=%d ppid=%d, fork() вернул 0\n",
               (int)getpid(), (int)getppid());
        sleep(1);
        printf("  [ребёнок] завершаюсь с кодом 0\n");
        exit(0);
    }

    /* ветка родителя: fork вернул PID ребёнка */
    printf("[родитель] pid=%d, fork() вернул %d\n", (int)getpid(), (int)pid);

    int status = 0;
    if (waitpid(pid, &status, 0) == -1) {
        perror("waitpid");
        exit(1);
    }
    printf("[родитель] ребёнок завершился: WIFEXITED=%d, код=%d\n",
           WIFEXITED(status), WEXITSTATUS(status));
}

/* ------------------------------------------------------------------ */
/* 2. exec(): замена образа процесса и статус завершения              */
/* ------------------------------------------------------------------ */
static void demo_exec(void)
{
    fflush(stdout);
    pid_t pid = fork();
    if (pid == -1) {
        perror("fork");
        exit(1);
    }

    if (pid == 0) {
        printf("  [ребёнок] pid=%d, сейчас вызову exec...\n", (int)getpid());
        execlp("ls", "ls", "-l", "--color=never", (char *)NULL);
        /* сюда попадаем, только если exec не удался */
        perror("execlp");
        _exit(127);
    }

    int status = 0;
    waitpid(pid, &status, 0);
    printf("[родитель] exec-процесс завершился: WIFEXITED=%d, код=%d\n",
           WIFEXITED(status), WEXITSTATUS(status));
}

/* ------------------------------------------------------------------ */
/* 3. Коды завершения: exit() против сигнала                          */
/* ------------------------------------------------------------------ */
static void demo_status(void)
{
    /* (а) ребёнок завершается сам */
    pid_t pid = fork();
    if (pid == 0) {
        printf("  [ребёнок 1] выхожу с кодом 7\n");
        exit(7);
    }
    int status = 0;
    waitpid(pid, &status, 0);
    printf("[родитель] exit(7): WIFEXITED=%d WEXITSTATUS=%d\n",
           WIFEXITED(status), WEXITSTATUS(status));

    /* (б) ребёнок убит сигналом */
    pid = fork();
    if (pid == 0) {
        printf("  [ребёнок 2] pid=%d, жду сигнал\n", (int)getpid());
        for (;;) {
            pause();              /* спим до сигнала */
        }
    }
    sleep(1);
    kill(pid, SIGTERM);
    waitpid(pid, &status, 0);
    printf("[родитель] SIGTERM: WIFSIGNALED=%d WTERMSIG=%d (%s)\n",
           WIFSIGNALED(status), WTERMSIG(status), strsignal(WTERMSIG(status)));
}

/* ------------------------------------------------------------------ */
/* 4. Сигналы: обработчик вместо завершения                           */
/* ------------------------------------------------------------------ */
static void demo_signal(void)
{
    fflush(stdout);
    install_handler(SIGINT, on_sigint);
    install_handler(SIGTERM, on_sigterm);

    printf("Обработчики SIGINT и SIGTERM установлены, pid=%d\n", (int)getpid());

    pid_t pid = fork();
    if (pid == 0) {
        printf("  [ребёнок] pid=%d, работаю; Ctrl+C мне не страшен\n", (int)getpid());
        while (!sigterm_seen) {
            pause();              /* ждём сигнал */
        }
        printf("  [ребёнок] получил SIGTERM (%d) и завершаюсь нормально\n",
               sigterm_seen);
        printf("  [ребёнок] SIGINT приходил %d раз(а) и был обработан\n",
               (int)sigint_count);
        exit(0);
    }

    sleep(1);
    printf("[родитель] отправляю ребёнку SIGINT\n");
    kill(pid, SIGINT);
    sleep(1);
    printf("[родитель] ребёнок жив после SIGINT, отправляю SIGTERM\n");
    kill(pid, SIGTERM);

    int status = 0;
    waitpid(pid, &status, 0);
    printf("[родитель] ребёнок завершился: код=%d\n", WEXITSTATUS(status));
}

/* ------------------------------------------------------------------ */
/* 5. Зомби: ребёнок умер, родитель не сделал wait                    */
/* ------------------------------------------------------------------ */
static void demo_zombie(void)
{
    fflush(stdout);
    pid_t pid = fork();
    if (pid == 0) {
        printf("  [ребёнок] pid=%d, сразу завершаюсь\n", (int)getpid());
        exit(0);
    }

    printf("[родитель] ребёнок %d уже мёртв, но wait() не вызван.\n", (int)pid);
    printf("[родитель] 5 секунд смотрите: ps -o pid,ppid,state,command -p %d\n",
           (int)pid);
    fflush(stdout);
    sleep(5);

    int status = 0;
    waitpid(pid, &status, 0);
    printf("[родитель] wait() выполнен, зомби %d исчез\n", (int)pid);
}

/* ------------------------------------------------------------------ */
int main(int argc, char **argv)
{
    const char *mode = (argc > 1) ? argv[1] : "";

    /* построчный сброс: иначе при перенаправлении вывода буфер копируется
       в дочерний процесс и строки дублируются */
    setvbuf(stdout, NULL, _IOLBF, 0);

    if (strcmp(mode, "fork") == 0) {
        demo_fork();
    } else if (strcmp(mode, "exec") == 0) {
        demo_exec();
    } else if (strcmp(mode, "status") == 0) {
        demo_status();
    } else if (strcmp(mode, "signal") == 0) {
        demo_signal();
    } else if (strcmp(mode, "zombie") == 0) {
        demo_zombie();
    } else {
        fprintf(stderr, "usage: %s {fork|exec|status|signal|zombie}\n", argv[0]);
        return 1;
    }
    return 0;
}

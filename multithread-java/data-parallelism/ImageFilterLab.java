import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Практическое занятие 3 по Multithread Java: параллелизм данных.
 * Вариант №3 — прямоугольный фильтр (box filter) с радиусами r по горизонтали
 * и k по вертикали.
 *
 * Фильтр заменяет каждый пиксель средним значением по прямоугольному окну
 * (2r+1) x (2k+1); на границах координаты ограничиваются (clamp), то есть
 * крайний пиксель повторяется.
 *
 * Параллельная версия делит изображение на горизонтальные полосы: каждый
 * поток обрабатывает свой диапазон строк и пишет в свою часть выходного
 * массива, поэтому потоки не мешают друг другу и синхронизация не нужна.
 *
 * Запуск:
 *   javac ImageFilterLab.java
 *   java ImageFilterLab                        input.png, output.png, r=9, k=5
 *   java ImageFilterLab in.png out.png 3 3     свои файлы и радиусы
 *   java ImageFilterLab --weak                 только замер слабой масштабируемости
 *
 * Программа измеряет время обработки для 1, 2, 4, 6, 8, 10, 12, 14 и 16
 * потоков (медиана из 5 прогонов), пишет results.csv и сохраняет
 * отфильтрованное изображение.
 */
public class ImageFilterLab {

    /** Радиус окна по горизонтали (вариант №3). */
    private static final int DEFAULT_R = 9;
    /** Радиус окна по вертикали (вариант №3). */
    private static final int DEFAULT_K = 5;

    private static final int[] THREADS = {1, 2, 4, 6, 8, 10, 12, 14, 16};
    private static final int REPEATS = 7;

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);

        boolean weak = args.length > 0 && args[0].equals("--weak");
        String inputName = weak ? (args.length > 1 ? args[1] : "input.png")
                                : (args.length > 0 ? args[0] : "input.png");
        String outputName = args.length > 1 && !weak ? args[1] : "output.png";
        int r = args.length > 2 && !weak ? Integer.parseInt(args[2]) : DEFAULT_R;
        int k = args.length > 3 && !weak ? Integer.parseInt(args[3]) : DEFAULT_K;

        Path input = Paths.get(inputName);
        if (!Files.exists(input)) {
            System.err.println("Нет файла " + input.toAbsolutePath());
            System.err.println("Положите PNG/BMP рядом с программой или укажите путь аргументом.");
            return;
        }

        // ---------- загрузка ----------
        long t0 = System.nanoTime();
        BufferedImage image = ImageIO.read(input.toFile());
        if (image == null) {
            System.err.println("Не удалось прочитать изображение: " + input);
            return;
        }
        int w = image.getWidth();
        int h = image.getHeight();
        int[] src = new int[w * h];
        image.getRGB(0, 0, w, h, src, 0, w);
        long loadMs = (System.nanoTime() - t0) / 1_000_000;

        System.out.printf("Image: %s, %d x %d (%.1f Mpix), r=%d, k=%d, window %dx%d%n",
                input.getFileName(), w, h, w * h / 1e6, r, k, 2 * r + 1, 2 * k + 1);

        if (weak) {
            weakScaling(src, w, h, r, k);
            return;
        }

        // ---------- прогрев JIT ----------
        int[] seq = new int[w * h];
        int[] par = new int[w * h];
        for (int i = 0; i < 2; i++) {
            filterRows(src, seq, w, h, r, k, 0, h);
        }
        runParallel(src, par, w, h, r, k, 4);

        // ---------- сохранение (последовательная часть) ----------
        BufferedImage outImage = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        outImage.setRGB(0, 0, w, h, seq, 0, w);
        long s0 = System.nanoTime();
        ImageIO.write(outImage, "png", Paths.get(outputName).toFile());
        long saveMs = (System.nanoTime() - s0) / 1_000_000;

        // ---------- измерения ----------
        System.out.println();
        System.out.println("threads | filter ms | total ms | S_filter | S_total |   E");
        System.out.println("--------+-----------+----------+----------+---------+------");

        // Все точки измеряются «по кругу»: в каждом раунде прогоняем 1, 2, 4, ...
        // потоков подряд. Так нагрев и фоновая нагрузка влияют на все точки
        // одинаково, а не только на последние.
        for (int idx = 0; idx < THREADS.length; idx++) {
            int p = THREADS[idx];
            if (p == 1) {
                filterRows(src, par, w, h, r, k, 0, h);
            } else {
                runParallel(src, par, w, h, r, k, p);
            }
        }

        long[][] samples = new long[THREADS.length][REPEATS];
        for (int rep = 0; rep < REPEATS; rep++) {
            for (int idx = 0; idx < THREADS.length; idx++) {
                int p = THREADS[idx];
                long start = System.nanoTime();
                if (p == 1) {
                    filterRows(src, par, w, h, r, k, 0, h);
                } else {
                    runParallel(src, par, w, h, r, k, p);
                }
                samples[idx][rep] = (System.nanoTime() - start) / 1_000_000;
            }
        }

        long[] filterMs = new long[THREADS.length];
        for (int idx = 0; idx < THREADS.length; idx++) {
            filterMs[idx] = median(samples[idx]);
        }

        long seqMs = filterMs[0];
        long total1 = loadMs + seqMs + saveMs;
        StringBuilder csv = new StringBuilder("threads,filter_ms,total_ms,speedup_filter,speedup_total,efficiency\n");

        for (int idx = 0; idx < THREADS.length; idx++) {
            int p = THREADS[idx];
            long ms = filterMs[idx];
            long total = loadMs + ms + saveMs;
            double speedupFilter = (double) seqMs / ms;
            double speedupTotal = (double) total1 / total;
            double eff = speedupFilter / p;

            System.out.printf("%7d | %9d | %8d | %8.2f | %7.2f | %5.2f%n",
                    p, ms, total, speedupFilter, speedupTotal, eff);
            csv.append(String.format("%d,%d,%d,%.3f,%.3f,%.3f%n",
                    p, ms, total, speedupFilter, speedupTotal, eff));
        }

        Files.write(Paths.get("results.csv"), csv.toString().getBytes(StandardCharsets.UTF_8));

        // ---------- проверка корректности ----------
        runParallel(src, par, w, h, r, k, 8);
        boolean same = Arrays.equals(seq, par);
        System.out.println();
        System.out.printf("Load: %d ms, save: %d ms, sequential part: %.2f%% of total%n",
                loadMs, saveMs, 100.0 * (loadMs + saveMs) / total1);
        System.out.println("Parallel result equals sequential: " + (same ? "yes" : "NO"));
        System.out.println("Filtered image saved to " + outputName + ", timings to results.csv");

        // для отчёта сохраняем результат 4 потоков
        runParallel(src, par, w, h, r, k, 4);
        BufferedImage out4 = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        out4.setRGB(0, 0, w, h, par, 0, w);
        ImageIO.write(out4, "png", Paths.get(outputName).toFile());
    }

    /** Прямоугольный фильтр по полосе строк [from, to). */
    private static void filterRows(int[] src, int[] dst, int w, int h,
                                   int r, int k, int from, int to) {
        int winW = 2 * r + 1;
        int winH = 2 * k + 1;
        int n = winW * winH;

        // Для каждой колонки заранее считаем ограниченные индексы x-dx..x+dx:
        // так clamp выполняется один раз на столбец, а не для каждого пикселя окна.
        int[] xs = new int[w * winW];
        for (int x = 0; x < w; x++) {
            for (int dx = -r; dx <= r; dx++) {
                xs[x * winW + (dx + r)] = clamp(x + dx, 0, w - 1);
            }
        }

        int[] rowPtr = new int[winH];
        for (int y = from; y < to; y++) {
            for (int dy = -k; dy <= k; dy++) {
                rowPtr[dy + k] = clamp(y + dy, 0, h - 1) * w;
            }
            for (int x = 0; x < w; x++) {
                int sa = 0, sr = 0, sg = 0, sb = 0;
                int base = x * winW;
                for (int row : rowPtr) {
                    for (int i = 0; i < winW; i++) {
                        int pixel = src[row + xs[base + i]];
                        sa += (pixel >>> 24) & 0xFF;
                        sr += (pixel >>> 16) & 0xFF;
                        sg += (pixel >>> 8) & 0xFF;
                        sb += pixel & 0xFF;
                    }
                }
                dst[y * w + x] = ((sa / n) << 24) | ((sr / n) << 16) | ((sg / n) << 8) | (sb / n);
            }
        }
    }

    /** Обработка изображения p потоками; полосы строк независимы. */
    private static void runParallel(int[] src, int[] dst, int w, int h,
                                    int r, int k, int p) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(p);
        try {
            List<Future<?>> tasks = new ArrayList<>(p);
            for (int i = 0; i < p; i++) {
                int from = (int) ((long) h * i / p);
                int to = (int) ((long) h * (i + 1) / p);
                tasks.add(pool.submit(() -> filterRows(src, dst, w, h, r, k, from, to)));
            }
            for (Future<?> task : tasks) {
                task.get();
            }
        } finally {
            pool.shutdown();
        }
    }

    /**
     * Слабая масштабируемость: на каждый поток приходится фиксированное число
     * строк (h/8), поэтому при росте p пропорционально растёт и изображение.
     * Идеальное время при этом не меняется, а E = T1 / Tp.
     */
    private static void weakScaling(int[] src, int w, int h, int r, int k) throws Exception {
        int rowsPerThread = h / 8;
        int[] counts = {1, 2, 4, 8};
        long base = 0;

        System.out.println();
        System.out.println("Weak scaling: " + rowsPerThread + " rows per thread, width " + w);
        System.out.println("threads | height | filter ms | E_weak");
        System.out.println("--------+--------+-----------+-------");

        for (int p : counts) {
            int hp = rowsPerThread * p;
            int[] s = Arrays.copyOf(src, w * hp);
            int[] d = new int[w * hp];

            runParallel(s, d, w, hp, r, k, p); // прогрев
            long[] times = new long[REPEATS];
            for (int i = 0; i < REPEATS; i++) {
                long start = System.nanoTime();
                runParallel(s, d, w, hp, r, k, p);
                times[i] = (System.nanoTime() - start) / 1_000_000;
            }
            long ms = median(times);
            if (p == 1) {
                base = ms;
            }
            System.out.printf("%7d | %6d | %9d | %6.2f%n", p, hp, ms, (double) base / ms);
        }
    }

    private static int clamp(int value, int min, int max) {
        return value < min ? min : Math.min(value, max);
    }

    private static long median(long[] values) {
        long[] copy = values.clone();
        Arrays.sort(copy);
        return copy[copy.length / 2];
    }
}

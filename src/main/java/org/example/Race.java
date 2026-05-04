package org.example;

import java.util.*;
import java.util.concurrent.*;

// Класс, отвечающий за проведение гонки
class Race {
    private static final long MIN_SLEEP = 1000;
    private static final long MAX_SLEEP_EXTRA = 5000;

    // Запуск гонки: создаёт пул потоков, синхронизаторы, запускает участников, собирает и выводит результаты
    public void startRace() throws InterruptedException, ExecutionException {
        ExecutorService executorService = Executors.newFixedThreadPool(10);
        Semaphore semaphore = new Semaphore(3);      // ограничение на въезд в тоннель
        CyclicBarrier cyclicBarrier = new CyclicBarrier(10); // одновременный старт после подготовки

        List<Future<Map.Entry<Long, String>>> futures = new ArrayList<>();

        // Создаём и запускаем 10 гонщиков
        for (int i = 0; i < 10; i++) {
            Callable<Map.Entry<Long, String>> task = new Callable<Map.Entry<Long, String>>() {
                @Override
                public Map.Entry<Long, String> call() throws Exception {
                    String name = Thread.currentThread().getName();
                    long startTime = System.currentTimeMillis();

                    prep();                     // подготовка
                    cyclicBarrier.await();      // ждём всех у барьера

                    firstHighway();             // первая трасса
                    semaphore.acquire();        // запрос разрешения на въезд в тоннель
                    try {
                        tunnelHighway();        // тоннель
                    } finally {
                        semaphore.release();    // освободили разрешение
                    }
                    lastHighway();              // финишная трасса

                    long finishTime = System.currentTimeMillis();
                    long resTime = finishTime - startTime;
                    return new AbstractMap.SimpleEntry<>(resTime, name);
                }
            };
            futures.add(executorService.submit(task));
        }

        executorService.shutdown();   // закроем для приёма новых задач

        // Собираем результаты: TreeMap автоматически сортирует по времени (ключу)
        Map<Long, String> results = new TreeMap<>();
        for (Future<Map.Entry<Long, String>> future : futures) {
            Map.Entry<Long, String> entry = future.get(); // ждём завершения
            results.put(entry.getKey(), entry.getValue());
        }

        printResults(results);
    }

    // Вывод результатов: сначала победитель, потом остальные
    private void printResults(Map<Long, String> results) {
        if (results.isEmpty()) {
            System.out.println("Нет результатов.");
            return;
        }
        List<Map.Entry<Long, String>> entries = new ArrayList<>(results.entrySet());
        Map.Entry<Long, String> winner = entries.get(0);
        System.out.println("\nПОБЕДИТЕЛЬ: " + winner.getValue() + " (время " + winner.getKey() + " мс)");
        System.out.println("\n=== ОСТАЛЬНЫЕ РЕЗУЛЬТАТЫ ===");
        for (int i = 1; i < entries.size(); i++) {
            Map.Entry<Long, String> entry = entries.get(i);
            System.out.println((i + 1) + ". " + entry.getValue() + " - " + entry.getKey() + " мс");
        }
    }

    // Вспомогательные методы этапов и задержек
    private void randomSleep() {
        try {
            Thread.sleep((long) (Math.random() * MAX_SLEEP_EXTRA + MIN_SLEEP));
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private void performStage(String startMsg, String finishMsg) {
        String name = Thread.currentThread().getName();
        System.out.println(name + " - " + startMsg);
        randomSleep();
        System.out.println(name + " - " + finishMsg);
    }

    private void prep() {
        String name = Thread.currentThread().getName();
        randomSleep();
        System.out.println(name + " - готов к заезду.");
    }

    private void firstHighway() {
        performStage("Заехал на трассу 1", "Покинул трассу 1");
    }

    private void tunnelHighway() {
        performStage("Заехал в тоннель", "Покинул тоннель");
    }

    private void lastHighway() {
        performStage("Заехал на финишную трассу", "Покинул финишную трассу");
    }
}


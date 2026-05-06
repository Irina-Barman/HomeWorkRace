package org.example;

import java.util.*;
import java.util.concurrent.*;

// Класс, отвечающий за проведение гонки
class Race {
    private static final long MIN_SLEEP = 1000;
    private static final long MAX_SLEEP_EXTRA = 5000;
    private static final int CAR_COUNT = 10;
    private static final ExecutorService executorService = Executors.newFixedThreadPool(10);
    private static final Semaphore semaphoreTunnel = new Semaphore(3); // ограничение на въезд в тоннель
    CyclicBarrier cyclicBarrier = new CyclicBarrier(10); // одновременный старт после подготовки




    // Запуск гонки: создаёт пул потоков, синхронизаторы, запускает участников, собирает и выводит результаты
    public void startRace() throws InterruptedException, ExecutionException {

        List<Future<Map.Entry<Long, String>>> futures = new ArrayList<>();

        // Создаём и запускаем 10 гонщиков
        for (int i = 0; i < CAR_COUNT; i++) {
            Callable<Map.Entry<Long, String>> task = new Callable<Map.Entry<Long, String>>() {

                @Override
                public Map.Entry<Long, String> call() throws Exception {
                    String name = Thread.currentThread().getName();
                    long startTime = System.currentTimeMillis();

                    prep();                     // подготовка
                    cyclicBarrier.await();      // ждём всех у барьера

                    firstHighway();             // первая трасса
                    semaphoreTunnel.acquire();        // запрос разрешения на въезд в тоннель
                    try {
                        tunnelHighway();        // тоннель
                    } finally {
                        semaphoreTunnel.release();    // освободили разрешение
                    }
                    lastHighway();              // финишная трасса

                    long finishTime = System.currentTimeMillis();
                    long resTime = finishTime - startTime;
                    return new AbstractMap.SimpleEntry<>(resTime, name);
                }
            };
            futures.add(executorService.submit(task));
        }

        executorService.shutdown();
        // Дожидаемся завершения всех задач (необязательно, но надёжнее)
        if (!executorService.awaitTermination(1, TimeUnit.MINUTES)) {
            executorService.shutdownNow();
        }

        // Собираем все результаты в список
        List<Map.Entry<Long, String>> results = new ArrayList<>();
        for (Future<Map.Entry<Long, String>> future : futures) {
            results.add(future.get());
        }

        // Сортируем по времени (ключу) – от меньшего к большему
        results.sort(Map.Entry.comparingByKey());

        printResults(results);
    }

    // Вывод результатов: сначала победитель, потом остальные
    private void printResults(List<Map.Entry<Long, String>> results) {
        if (results.isEmpty()) {
            System.out.println("Нет результатов.");
            return;
        }
        Map.Entry<Long, String> winner = results.get(0);
        System.out.println("\nWINNER: " + winner.getValue() +
                " (Time " + winner.getKey() + " ms)");
        System.out.println("\nOTHER RESULTS: ");
        for (int i = 1; i < results.size(); i++) {
            Map.Entry<Long, String> entry = results.get(i);
            System.out.println((i + 1) + ". " + entry.getValue() +
                    " - " + entry.getKey() + " ms");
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
        System.out.println(name + " - started prepared.");
        randomSleep();
        System.out.println(name + " - finished prepared.");
    }

    private void firstHighway() {
        performStage("started the first track", "finished the first track");
    }

    private void tunnelHighway() {
        performStage("tarted the tunnel", "finished tunnel");
    }

    private void lastHighway() {
        performStage("started the last track", "finished the last track");
    }
}


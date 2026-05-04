package org.example;

import java.util.concurrent.ExecutionException;

public class Main {
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        Race race = new Race();
        race.startRace();
    }
}
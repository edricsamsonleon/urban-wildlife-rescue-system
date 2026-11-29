package ui;

import exception.FileStorageException;
import service.FileHandler;
import service.RescueService;

public class Main {
    public static void main(String[] args) {
        try {
            FileHandler fileHandler = new FileHandler();
            RescueService rescueService = new RescueService(fileHandler);
            ConsoleUI consoleUI = new ConsoleUI(rescueService);
            consoleUI.start();
        } catch (FileStorageException e) {
            System.err.println("[FATAL] Could not initialize CSV storage: " + e.getMessage());
        }
    }
}
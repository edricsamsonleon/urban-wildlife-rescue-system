package ui;

import exception.RescueSystemException;
import model.Incident;
import model.IncidentStatus;
import model.RescueTeam;
import service.RescueService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

public class ConsoleUI {
    private final RescueService rescueService;
    private final Scanner scanner;

    public ConsoleUI(RescueService rescueService) {
        this.rescueService = rescueService;
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        boolean running = true;
        while (running) {
            System.out.println("\n=======================================================");
            System.out.println("   URBAN WILDLIFE RESCUE COORDINATION SYSTEM (CLI)");
            System.out.println("=======================================================");
            System.out.println("1. Reporter Portal (Report & Track Incidents)");
            System.out.println("2. Rescue Coordinator Portal (Manage Teams & Oversight)");
            System.out.println("3. Rescue Team Portal (View Missions & Update Progress)");
            System.out.println("4. Run Multithreading Dispatch Simulation (Viva Demo)");
            System.out.println("0. Exit Application");
            System.out.println("-------------------------------------------------------");

            int choice = readInt("Select role or option: ");
            switch (choice) {
                case 1 -> showReporterMenu();
                case 2 -> showCoordinatorMenu();
                case 3 -> showTeamMenu();
                case 4 -> runConcurrencyDemo();
                case 0 -> {
                    System.out.println("Shutting down worker threads and exiting...");
                    rescueService.shutdown();
                    running = false;
                }
                default -> System.out.println("[!] Invalid choice. Please select 0-4.");
            }
        }
    }

    private void showReporterMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- REPORTER PORTAL ---");
            System.out.println("1. Report a Wildlife Incident");
            System.out.println("2. View My Reported Incidents");
            System.out.println("3. Lookup Incident by ID");
            System.out.println("0. Back to Main Menu");

            int choice = readInt("Enter choice: ");
            switch (choice) {
                case 1 -> handleReportIncident();
                case 2 -> handleViewReporterIncidents();
                case 3 -> handleLookupIncident();
                case 0 -> back = true;
                default -> System.out.println("[!] Invalid option.");
            }
        }
    }

    private void handleReportIncident() {
        try {
            System.out.println("\n[Report New Wildlife Incident]");
            String animalType = readNonEmpty("Animal category (bird/mammal/reptile/amphibian/marine/other): ");
            String condition = readNonEmpty("Condition (e.g., critical/trapped/injured/sick/displaced): ");
            String location = readNonEmpty("Approximate location (e.g., Galle Road highway, rooftop, park): ");
            int count = readInt("Number of animals affected: ");
            boolean danger = readBoolean("Is there immediate danger to animal or public? (yes/no): ");
            String reqInput = readLine("Special requirements (comma-separated, e.g., ladder,net,medical or leave blank): ");
            List<String> requirements = parseCommaList(reqInput);
            String reporterName = readNonEmpty("Your name: ");
            String reporterContact = readNonEmpty("Your contact number/email: ");

            Future<String> futureResult = rescueService.reportAndDispatchAsync(
                    animalType, condition, location, count, danger, requirements, reporterName, reporterContact);
            System.out.println("Dispatch result: " + futureResult.get());
        } catch (RescueSystemException e) {
            System.out.println("[ERROR] " + e.getMessage());
        } catch (ExecutionException e) {
            System.out.println("[ERROR] " + (e.getCause() != null ? e.getCause().getMessage() : e.getMessage()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("[ERROR] Dispatch interrupted.");
        }
    }

    private void handleViewReporterIncidents() {
        String name = readNonEmpty("Enter your reporter name: ");
        List<Incident> list = rescueService.getIncidentsByReporter(name);
        if (list.isEmpty()) {
            System.out.println("No incidents found under reporter: " + name);
        } else {
            System.out.println("\nYour Reported Incidents:");
            list.forEach(inc -> System.out.println("  " + inc));
        }
    }

    private void handleLookupIncident() {
        String id = readNonEmpty("Enter Incident ID (e.g., INC-1001): ");
        rescueService.findIncidentById(id).ifPresentOrElse(
                inc -> System.out.println("  " + inc),
                () -> System.out.println("[!] Incident not found: " + id)
        );
    }

    private void showCoordinatorMenu() {
        System.out.println("[Info] Coordinator menu coming in next commit.");
    }

    private void showTeamMenu() {
        System.out.println("[Info] Rescue Team menu coming in next commit.");
    }

    private void runConcurrencyDemo() {
        System.out.println("[Info] Concurrency demo coming in next commit.");
    }

    protected String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    protected String readNonEmpty(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isEmpty()) return value;
            System.out.println("[!] Input cannot be empty.");
        }
    }

    protected int readInt(String prompt) {
        while (true) {
            String raw = readLine(prompt);
            try {
                return Integer.parseInt(raw);
            } catch (NumberFormatException e) {
                System.out.println("[!] Please enter a valid integer number.");
            }
        }
    }

    protected boolean readBoolean(String prompt) {
        while (true) {
            String raw = readLine(prompt).toLowerCase();
            if (raw.equals("yes") || raw.equals("y") || raw.equals("true")) return true;
            if (raw.equals("no") || raw.equals("n") || raw.equals("false")) return false;
            System.out.println("[!] Please enter yes or no.");
        }
    }

    protected List<String> parseCommaList(String raw) {
        List<String> list = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) return list;
        for (String item : raw.split(",")) {
            if (!item.trim().isEmpty()) list.add(item.trim().toLowerCase());
        }
        return list;
    }

    protected Set<String> parseCommaSet(String raw) {
        return new HashSet<>(parseCommaList(raw));
    }
}
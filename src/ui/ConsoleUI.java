package ui;

import exception.RescueSystemException;
import model.Incident;
import model.IncidentStatus;
import model.RescueTeam;
import service.RescueService;

import java.util.ArrayList;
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
        boolean back = false;
        while (!back) {
            System.out.println("\n--- RESCUE COORDINATOR PORTAL ---");
            System.out.println("1. Register New Rescue Team");
            System.out.println("2. Update Rescue Team Profile & Capacity");
            System.out.println("3. View All Rescue Teams");
            System.out.println("4. View All Incidents (Sorted by Priority)");
            System.out.println("5. Re-run Pending Queue Auto-Assignment");
            System.out.println("6. Override Incident Status");
            System.out.println("7. View Operational Summary Report");
            System.out.println("0. Back to Main Menu");

            int choice = readInt("Enter choice: ");
            switch (choice) {
                case 1 -> handleRegisterTeam();
                case 2 -> handleUpdateTeamProfile();
                case 3 -> handleViewAllTeams();
                case 4 -> handleViewAllIncidents();
                case 5 -> handleTriggerQueueProcessing();
                case 6 -> handleCoordinatorOverrideStatus();
                case 7 -> System.out.println(rescueService.generateOperationalReport());
                case 0 -> back = true;
                default -> System.out.println("[!] Invalid option.");
            }
        }
    }

    private void handleRegisterTeam() {
        try {
            System.out.println("\n[Register New Rescue Team]");
            String teamId = readNonEmpty("Team ID (e.g., TEAM-01): ");
            String teamName = readNonEmpty("Team Name (e.g., Raptor & Avian Unit): ");
            List<String> members = parseCommaList(readNonEmpty("Member names (comma-separated): "));
            Set<String> animals = parseCommaSet(
                    readNonEmpty("Supported animal categories (comma-separated, e.g., bird,mammal or all): "));
            Set<String> skills = parseCommaSet(readLine("Rescue skills (comma-separated, e.g., climbing,medical): "));
            Set<String> equipment = parseCommaSet(readLine("Equipment (comma-separated, e.g., ladder,net,cage): "));
            int capacity = readInt("Maximum concurrent incident capacity: ");

            RescueTeam created = rescueService.registerTeam(
                    teamId, teamName, members, animals, skills, equipment, capacity);
            System.out.println("Registered successfully: " + created);
        } catch (RescueSystemException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }

    private void handleUpdateTeamProfile() {
        try {
            String teamId = readNonEmpty("Enter Team ID to update: ");
            List<String> members = parseCommaList(readLine("New members (comma-separated, blank to keep current): "));
            Set<String> animals = parseCommaSet(readLine("New animal categories (blank to keep current): "));
            Set<String> skills = parseCommaSet(readLine("New skills (comma-separated): "));
            Set<String> equipment = parseCommaSet(readLine("New equipment (comma-separated): "));
            int maxCapacity = readInt("New maximum capacity: ");

            rescueService.updateTeamProfile(teamId, members, animals, skills, equipment, maxCapacity);
            System.out.println("Team profile updated and pending queue reassessed.");
        } catch (RescueSystemException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }

    private void handleViewAllTeams() {
        List<RescueTeam> teams = rescueService.getAllTeams();
        if (teams.isEmpty()) {
            System.out.println("No rescue teams registered yet.");
        } else {
            System.out.println("\nRegistered Rescue Teams:");
            teams.forEach(t -> System.out.println("  " + t));
        }
    }

    private void handleViewAllIncidents() {
        List<Incident> incidents = rescueService.getAllIncidents();
        if (incidents.isEmpty()) {
            System.out.println("No incidents recorded.");
        } else {
            System.out.println("\nAll Incidents (Highest Priority First):");
            incidents.forEach(i -> System.out.println("  " + i));
        }
    }

    private void handleTriggerQueueProcessing() {
        try {
            int assigned = rescueService.processPendingQueue();
            System.out.println("Queue processing complete. Newly assigned incidents: " + assigned);
        } catch (RescueSystemException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }

    private void handleCoordinatorOverrideStatus() {
        try {
            String incidentId = readNonEmpty("Enter Incident ID: ");
            String statusRaw = readNonEmpty("New status (PENDING_ASSIGNMENT / ASSIGNED / IN_PROGRESS / COMPLETED): ");
            IncidentStatus status = IncidentStatus.valueOf(statusRaw.toUpperCase());
            rescueService.updateIncidentStatus(incidentId, status, null);
            System.out.println("Incident " + incidentId + " updated to " + status);
        } catch (IllegalArgumentException e) {
            System.out.println("[ERROR] Invalid status name.");
        } catch (RescueSystemException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }

    private void showTeamMenu() {
        String teamId = readNonEmpty("\nEnter your Rescue Team ID (e.g., TEAM-01): ").toUpperCase();
        boolean back = false;
        while (!back) {
            System.out.println("\n--- RESCUE TEAM PORTAL (" + teamId + ") ---");
            System.out.println("1. View Assigned Incidents");
            System.out.println("2. Start Rescue (Mark Incident IN_PROGRESS)");
            System.out.println("3. Complete Rescue (Mark Incident COMPLETED)");
            System.out.println("4. Set Team Availability (AVAILABLE / UNAVAILABLE)");
            System.out.println("0. Back to Main Menu");

            int choice = readInt("Enter choice: ");
            switch (choice) {
                case 1 -> {
                    List<Incident> assigned = rescueService.getIncidentsByTeam(teamId);
                    if (assigned.isEmpty()) {
                        System.out.println("No incidents currently assigned to " + teamId);
                    } else {
                        assigned.forEach(i -> System.out.println("  " + i));
                    }
                }
                case 2 -> handleTeamIncidentProgress(teamId, IncidentStatus.IN_PROGRESS);
                case 3 -> handleTeamIncidentProgress(teamId, IncidentStatus.COMPLETED);
                case 4 -> handleToggleTeamAvailability(teamId);
                case 0 -> back = true;
                default -> System.out.println("[!] Invalid option.");
            }
        }
    }

    private void handleTeamIncidentProgress(String teamId, IncidentStatus nextStatus) {
        try {
            String incidentId = readNonEmpty("Enter Incident ID: ");
            rescueService.updateIncidentStatus(incidentId, nextStatus, teamId);
            System.out.println("Incident " + incidentId + " updated to " + nextStatus + ".");
        } catch (RescueSystemException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }

    private void handleToggleTeamAvailability(String teamId) {
        try {
            boolean available = readBoolean("Set team as AVAILABLE for dispatch? (yes/no): ");
            rescueService.updateTeamAvailability(teamId, available);
            System.out.println("Team " + teamId + " availability updated.");
        } catch (RescueSystemException e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }

    private void runConcurrencyDemo() {
        System.out.println("\n[Running Concurrent Multi-Thread Incident Dispatch Simulation...]");
        try {
            List<Future<String>> futures = new ArrayList<>();
            futures.add(rescueService.reportAndDispatchAsync(
                    "bird", "injured wing", "Viharamahadevi Park", 1, false,
                    List.of("net"), "Nimal", "0771112233"));
            futures.add(rescueService.reportAndDispatchAsync(
                    "mammal", "critical bleeding", "Galle Road highway", 2, true,
                    List.of("medical"), "Kasun", "0772223344"));
            futures.add(rescueService.reportAndDispatchAsync(
                    "reptile", "trapped in drain", "Colombo 07 street", 1, true,
                    List.of("snake_hook"), "Amaya", "0773334455"));
            futures.add(rescueService.reportAndDispatchAsync(
                    "bird", "trapped on rooftop", "Kandy Town rooftop", 3, true,
                    List.of("ladder", "net"), "Suresh", "0774445566"));
            futures.add(rescueService.reportAndDispatchAsync(
                    "mammal", "abandoned pups", "residential garden", 5, false,
                    List.of("cage"), "Dilini", "0775556677"));

            for (Future<String> future : futures) {
                System.out.println("  " + future.get());
            }
            System.out.println("All 5 concurrent submissions processed safely without race conditions.");
        } catch (Exception e) {
            System.out.println("[ERROR] Simulation failed: " + e.getMessage());
        }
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
package app;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;

import exceptions.InvalidInputException;
import exceptions.InvalidTeamException;
import model.AnimalCondition;
import model.AnimalType;
import model.Equipment;
import model.IncidentStatus;
import model.Person;
import model.Reporter;
import model.RescueCoordinator;
import model.RescueIncident;
import model.RescueTeam;
import model.ReporterType;
import model.Skill;
import model.TeamMember;
import model.TeamRole;
import service.IncidentManager;
import util.AppLogger;
import util.TextHelper;

// Console menu for the Urban Wildlife Rescue Coordination System
public class Main {

    private static Scanner scanner = new Scanner(System.in);
    private static IncidentManager manager = new IncidentManager();
    private static RescueCoordinator coordinator =
            new RescueCoordinator("Coordinator", "0770000000", "C001", manager);

    public static void main(String[] args) {
        loadData();
        AppLogger.info("System started");

        boolean running = true;
        while (running) {
            showSignIn();
            String role = askRequired("Choose: ");
            try {
                switch (role) {
                    case "1":
                        reporterMenu();
                        break;
                    case "2":
                        coordinatorMenu();
                        break;
                    case "3":
                        teamMenu();
                        break;
                    case "0":
                        running = false;
                        break;
                    default:
                        System.out.println("Please enter one of the numbers in the list.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
                AppLogger.error("Error: " + e.getMessage());
            } catch (RuntimeException e) {
                showUnexpected(e);
            }
        }
        System.out.println("Goodbye.");
        AppLogger.info("System closed");
    }

    // Last safety net: any other runtime error is shown as a message, not as a stack trace
    private static void showUnexpected(RuntimeException e) {
        String reason = (e.getMessage() == null) ? e.getClass().getSimpleName() : e.getMessage();
        System.out.println("Something went wrong: " + reason + ". Returning to the menu.");
        AppLogger.error("Unexpected problem: " + reason);
    }

    // The first screen: the user chooses who they are
    private static void showSignIn() {
        System.out.println();
        System.out.println("===== URBAN WILDLIFE RESCUE COORDINATION SYSTEM =====");
        System.out.println("Who are you signing in as?");
        System.out.println("1. Reporter");
        System.out.println("2. Rescue Team Coordinator");
        System.out.println("3. Rescue Team");
        System.out.println("0. Exit");
    }

    // ---------------- Reporter ----------------

    private static void reporterMenu() {
        System.out.println("--- Reporter sign in ---");
        String name = askText("Your name: ", a -> Person.checkName(a));
        ReporterType type = ReporterType.fromText(askChoice("Reporter type (public / staff): ",
                a -> ReporterType.fromText(a)));
        String contact = askText("Your contact (phone number or email): ",
                a -> RescueIncident.checkContact(a));
        Reporter reporter = new Reporter(name, contact, type, manager);
        // a Person variable: displayDetails() uses the getRole() of the real object
        Person user = reporter;
        System.out.print("Signed in as ");
        user.displayDetails();
        AppLogger.info("Reporter signed in: " + name);

        boolean signedIn = true;
        while (signedIn) {
            System.out.println();
            System.out.println("---------- REPORTER MENU ----------");
            System.out.println("1. Report an incident");
            System.out.println("0. Sign out");
            String choice = askRequired("Choose an option: ");
            try {
                switch (choice) {
                    case "1":
                        reportIncident(reporter, contact);
                        break;
                    case "0":
                        signedIn = false;
                        break;
                    default:
                        System.out.println("Please enter one of the numbers in the menu.");
                }
            } catch (IllegalArgumentException e) {
                // all our validation errors are IllegalArgumentExceptions
                System.out.println("Error: " + e.getMessage());
                AppLogger.error("Error: " + e.getMessage());
            } catch (RuntimeException e) {
                showUnexpected(e);
            } catch (IOException e) {
                System.out.println("File problem: " + e.getMessage());
                AppLogger.error("File problem: " + e.getMessage());
            }
        }
        System.out.println("Signed out.");
    }

    // ---------------- Rescue Team Coordinator ----------------

    private static void coordinatorMenu() {
        Person user = coordinator;
        System.out.print("Signed in as ");
        user.displayDetails();
        AppLogger.info("Rescue Team Coordinator signed in");

        boolean signedIn = true;
        while (signedIn) {
            System.out.println();
            System.out.println("---------- COORDINATOR MENU ----------");
            System.out.println(" 1. View incidents (highest priority first)");
            System.out.println(" 2. Register a rescue team");
            System.out.println(" 3. List rescue teams");
            System.out.println(" 4. Search teams and assign a team to an incident");
            System.out.println(" 5. Generate rescue report");
            System.out.println(" 6. Process a batch of reports from a file");
            System.out.println(" 7. Search teams for all waiting incidents");
            System.out.println(" 8. Recalculate all priorities");
            System.out.println(" 0. Sign out");
            String choice = askRequired("Choose an option: ");
            try {
                switch (choice) {
                    case "1":
                        viewIncidents();
                        break;
                    case "2":
                        registerTeam();
                        break;
                    case "3":
                        listTeams();
                        break;
                    case "4":
                        assignTeam();
                        break;
                    case "5":
                        generateReport();
                        break;
                    case "6":
                        reportBatch();
                        break;
                    case "7":
                        searchWaitingIncidents();
                        break;
                    case "8":
                        recalculatePriorities();
                        break;
                    case "0":
                        signedIn = false;
                        break;
                    default:
                        System.out.println("Please enter one of the numbers in the menu.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
                AppLogger.error("Error: " + e.getMessage());
            } catch (RuntimeException e) {
                showUnexpected(e);
            } catch (IOException e) {
                System.out.println("File problem: " + e.getMessage());
                AppLogger.error("File problem: " + e.getMessage());
            }
        }
        System.out.println("Signed out.");
    }

    // ---------------- Rescue Team ----------------

    private static void teamMenu() {
        System.out.println("--- Rescue Team sign in ---");
        String teamId = askRequired("Your team ID (for example T001): ");
        RescueTeam team = manager.findTeam(teamId);
        System.out.println("Signed in as Rescue Team " + team.getTeamId() + ". Team members:");
        for (TeamMember member : team.getMembers()) {
            Person person = member;
            System.out.print("  ");
            person.displayDetails();
        }
        AppLogger.info("Rescue Team " + team.getTeamId() + " signed in");

        boolean signedIn = true;
        while (signedIn) {
            System.out.println();
            System.out.println("---------- RESCUE TEAM MENU ----------");
            System.out.println("1. View incidents (highest priority first)");
            System.out.println("2. Update the status of an incident assigned to my team");
            System.out.println("0. Sign out");
            String choice = askRequired("Choose an option: ");
            try {
                switch (choice) {
                    case "1":
                        viewIncidents();
                        break;
                    case "2":
                        updateStatus(team);
                        break;
                    case "0":
                        signedIn = false;
                        break;
                    default:
                        System.out.println("Please enter one of the numbers in the menu.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
                AppLogger.error("Error: " + e.getMessage());
            } catch (RuntimeException e) {
                showUnexpected(e);
            } catch (IOException e) {
                System.out.println("File problem: " + e.getMessage());
                AppLogger.error("File problem: " + e.getMessage());
            }
        }
        System.out.println("Signed out.");
    }

    // Load the CSV files when the program starts
    private static void loadData() {
        try {
            manager.loadTeams();
            System.out.println("Teams loaded: " + manager.getTeams().size());
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("Could not load teams: " + e.getMessage());
            AppLogger.error("Could not load teams: " + e.getMessage());
        }
        try {
            manager.loadIncidents();
            System.out.println("Incidents loaded.");
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("Could not load incidents: " + e.getMessage());
            AppLogger.error("Could not load incidents: " + e.getMessage());
        }
    }

    // Show a question and read the answer
    private static String ask(String question) {
        System.out.print(question);
        if (!scanner.hasNextLine()) {
            // no more input (for example Ctrl+D), so leave the program
            System.out.println();
            System.out.println("Goodbye.");
            AppLogger.info("System closed (no more input)");
            System.exit(0);
        }
        return scanner.nextLine().trim();
    }

    // Ask again until the answer is not blank
    private static String askRequired(String question) {
        String answer = ask(question);
        while (answer.isEmpty()) {
            System.out.println("This cannot be left blank. Please try again.");
            answer = ask(question);
        }
        return answer;
    }

    // ---------------- checked input ----------------

    // A check that throws an IllegalArgumentException when the answer is not valid.
    // The rules are in the model classes (for example Animal.checkType).
    private interface Check {
        void check(String answer);
    }

    // Ask until the answer passes the check. Only this question is asked again.
    // An optional question may be left empty. A list answer may contain ; between the items.
    private static String askValid(String question, boolean required, boolean list, Check check) {
        while (true) {
            String raw = required ? askRequired(question) : ask(question);
            String answer = tidy(raw, list);
            if (answer.isEmpty() && !required) {
                return answer;
            }
            try {
                check.check(answer);
                return answer;
            } catch (IllegalArgumentException e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    // Remove hidden characters, and tell the user when the answer is changed.
    // In normal text , : ; are replaced by a space. In a list a comma becomes ; and : is removed.
    private static String tidy(String raw, boolean list) {
        String clean = raw.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").trim();
        String text;
        if (list) {
            text = clean.replace(",", ";").replace(":", " ");
        } else {
            text = clean.replace(",", " ").replace(":", " ").replace(";", " ");
        }
        text = text.replaceAll("\\s+", " ").trim();
        if (!text.equals(clean)) {
            String rule = list ? "Items are separated by ; and : is not allowed"
                    : ", : ; are not allowed";
            System.out.println("  Note: " + rule + ", so the answer was saved as \"" + text + "\".");
        } else if (!clean.equals(raw)) {
            System.out.println("  Note: hidden characters were removed.");
        }
        return text;
    }

    // Normal text (a name, a location). The check gives the reason when it is not valid.
    private static String askText(String question, Check check) {
        return askValid(question, true, false, check);
    }

    // A list separated by ; (required or optional)
    private static String askList(String question, boolean required, Check check) {
        return askValid(question, required, true, check);
    }

    // One of a fixed list of words (for example public / staff), in lower case
    private static String askChoice(String question, Check check) {
        return askValid(question, true, false, check).toLowerCase();
    }

    // yes or no
    private static String askYesNo(String question) {
        return askChoice(question, a -> RescueIncident.checkDanger(a));
    }

    // A whole number from min to max
    private static int askWholeNumber(String question, int min, int max) {
        String answer = askValid(question, true, false, a -> {
            int number;
            try {
                number = Integer.parseInt(a);
            } catch (NumberFormatException e) {
                throw new InvalidInputException("Please enter a whole number from " + min + " to " + max);
            }
            if (number < min || number > max) {
                throw new InvalidInputException("Please enter a whole number from " + min + " to " + max);
            }
        });
        return Integer.parseInt(answer);
    }

    // Check every item of a list (for example the equipment): not longer than 30 characters
    private static void checkItems(String text, String what) {
        for (String item : TextHelper.splitList(text)) {
            if (item.length() > RescueTeam.MAX_ITEM_LENGTH) {
                throw new InvalidInputException("Each " + what + " can have at most "
                        + RescueTeam.MAX_ITEM_LENGTH + " characters: " + item);
            }
        }
    }

    // ---------------- actions ----------------

    // Report an incident (SD1)
    private static void reportIncident(Reporter reporter, String contact) throws IOException {
        System.out.println("--- Report an incident ---");
        String[] details = new String[7];
        details[0] = askChoice("Animal type (bird / reptile / mammal / amphibian): ",
                a -> AnimalType.fromText(a));
        details[1] = askChoice("Condition (injured / trapped / displaced / abandoned): ",
                a -> AnimalCondition.fromText(a));
        details[2] = askText("Approximate location (for example Galle Road Colombo 03): ",
                a -> RescueIncident.checkLocation(a));
        details[3] = String.valueOf(askWholeNumber("Number of animals (1 to "
                + RescueIncident.MAX_ANIMALS + "): ", 1, RescueIncident.MAX_ANIMALS));
        details[4] = askYesNo("Immediate danger (yes / no): ");
        details[5] = askList("Special requirements (for example climbing equipment;animal carrier, "
                + "or press Enter for none): ", false, a -> RescueIncident.checkRequirements(a));
        details[6] = contact;

        RescueIncident incident = reporter.submitReport(details);
        System.out.println("Incident reported. Your incident ID is " + incident.getIncidentId());
        System.out.println("Priority: " + incident.getPriorityLevel() + " (score "
                + incident.getPriorityScore() + ")");
    }

    // View incidents
    private static void viewIncidents() throws IOException {
        List<RescueIncident> incidents = manager.getIncidentsByPriority();
        if (incidents.isEmpty()) {
            System.out.println("There are no incidents yet.");
            return;
        }
        System.out.printf("%-8s %-10s %-9s %-10s %-30s %-5s %-20s %s%n", "ID", "PRIORITY", "ANIMAL",
                "CONDITION", "LOCATION", "NO.", "STATUS", "TEAM");
        for (RescueIncident incident : incidents) {
            System.out.println(incident);
        }
        String id = ask("Enter an incident ID to see its details (or press Enter to go back): ");
        if (!id.isEmpty()) {
            System.out.println(manager.findIncident(id).getDetails());
        }
    }

    // Register a rescue team
    private static void registerTeam() throws IOException {
        System.out.println("--- Register a rescue team ---");
        String teamId = askText("Team ID (for example T006): ", a -> {
            RescueTeam.checkTeamId(a);
            for (RescueTeam old : manager.getTeams()) {
                if (old.getTeamId().equalsIgnoreCase(a)) {
                    throw new InvalidTeamException("Team ID already exists: " + a);
                }
            }
        });
        String members = askList("Member names separated by ; (for example Nimal;Kamal): ", true, a -> {
            if (TextHelper.splitList(a).isEmpty()) {
                throw new InvalidTeamException("A team needs at least one member");
            }
            for (String name : TextHelper.splitList(a)) {
                Person.checkName(name);
            }
        });
        String categories = askList("Animal categories separated by ; (for example bird;mammal): ", true,
                a -> RescueTeam.checkCategories(AnimalType.fromTexts(TextHelper.splitList(a))));
        String skills = askList("Skills separated by ; (first aid;trapped rescue;relocation;animal care): ",
                true, a -> RescueTeam.checkSkills(Skill.fromTexts(TextHelper.splitList(a))));
        String equipment = askList("Equipment separated by ; (for example climbing equipment;animal carrier, "
                + "or press Enter for none): ", false, a -> checkItems(a, "equipment name"));
        int maxIncidents = askWholeNumber("Maximum number of incidents at the same time (1 to "
                + RescueTeam.MAX_INCIDENTS_LIMIT + "): ", 1, RescueTeam.MAX_INCIDENTS_LIMIT);
        String areas = askList("Service areas separated by ; (for example Colombo;Gampaha, "
                + "or press Enter for none): ", false, a -> checkItems(a, "service area"));

        RescueTeam team = new RescueTeam(teamId, AnimalType.fromTexts(TextHelper.splitList(categories)),
                Skill.fromTexts(TextHelper.splitList(skills)), maxIncidents);
        int number = 1;
        for (String member : TextHelper.splitList(members)) {
            String name = TextHelper.clean(member).replace(":", " ");
            team.addMember(new TeamMember(name, "N/A", "M" + number, TeamRole.RESCUER));
            number++;
        }
        for (String area : TextHelper.splitList(areas)) {
            team.addServiceArea(TextHelper.clean(area));
        }
        number = 1;
        for (String item : TextHelper.splitList(equipment)) {
            String type = TextHelper.clean(item).replace(":", " ");
            team.addEquipment(new Equipment("E" + number, type, type));
            number++;
        }

        coordinator.registerTeam(team);
        System.out.println("Team " + team.getTeamId() + " registered.");
    }

    // List rescue teams
    private static void listTeams() {
        List<RescueTeam> teams = manager.getTeams();
        if (teams.isEmpty()) {
            System.out.println("There are no teams yet.");
            return;
        }
        System.out.printf("%-6s %-12s %s%n", "ID", "STATUS", "WORKLOAD / DETAILS");
        for (RescueTeam team : teams) {
            System.out.println(team);
        }
    }

    // Assign a rescue team
    private static void assignTeam() throws IOException {
        System.out.println("--- Assign a rescue team ---");
        String id = askRequired("Incident ID (for example INC-001): ");
        RescueIncident incident = manager.findIncident(id);
        List<RescueTeam> suitable = manager.searchAvailableTeams(incident);

        if (suitable.isEmpty()) {
            System.out.println("No suitable team is available. The incident is now Pending Assignment.");
            return;
        }
        System.out.println("Suitable teams (best first):");
        for (int i = 0; i < suitable.size(); i++) {
            System.out.println((i + 1) + ". " + suitable.get(i));
        }
        int choice = askWholeNumber("Choose a team number (0 to cancel): ", 0, suitable.size());
        if (choice == 0) {
            System.out.println("Cancelled.");
            return;
        }
        coordinator.assignTeam(incident, suitable.get(choice - 1));
        System.out.println("Team " + suitable.get(choice - 1).getTeamId() + " assigned to "
                + incident.getIncidentId());
    }

    // Update the status of an incident (SD5)
    private static void updateStatus(RescueTeam team) throws IOException {
        System.out.println("--- Update incident status ---");
        String id = askRequired("Incident ID: ");
        RescueIncident incident = manager.findIncident(id);
        if (!incident.getAssignedTeamId().equalsIgnoreCase(team.getTeamId())) {
            throw new InvalidInputException("Incident " + incident.getIncidentId()
                    + " is not assigned to your team");
        }
        int choice = askWholeNumber("New status (1 = In progress, 2 = Completed): ", 1, 2);
        IncidentStatus status = (choice == 1) ? IncidentStatus.IN_PROGRESS : IncidentStatus.COMPLETED;
        manager.updateStatus(id, status);
        System.out.println("Incident " + id.toUpperCase() + " updated to " + status);
    }

    // Generate the rescue report (SD6)
    private static void generateReport() throws IOException {
        String report = coordinator.generateReport();
        System.out.println(report);
        System.out.println("Report saved to data/rescue_report.txt");
    }

    // Process a batch of reports
    private static void reportBatch() throws IOException {
        String path = ask("Batch file (press Enter for data/incoming_reports.csv): ");
        if (path.isEmpty()) {
            path = "data/incoming_reports.csv";
        }
        List<String[]> reports = manager.loadReportBatch(path);
        System.out.println("Processing " + reports.size() + " reports at the same time...");
        for (String result : manager.reportBatch(reports)) {
            System.out.println(result);
        }
    }

    // Search teams for all waiting incidents
    private static void searchWaitingIncidents() throws IOException {
        List<String> results = manager.searchTeamsForWaitingIncidents();
        if (results.isEmpty()) {
            System.out.println("No incident is waiting for a team.");
        }
        for (String result : results) {
            System.out.println(result);
        }
    }

    // Recalculate all priorities
    private static void recalculatePriorities() throws IOException {
        int count = manager.recalculatePriorities();
        System.out.println("Priorities calculated for " + count + " incidents.");
    }
}

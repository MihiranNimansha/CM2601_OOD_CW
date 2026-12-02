package model;

import java.util.ArrayList;
import java.util.List;

import exceptions.InvalidInputException;
import exceptions.InvalidPriorityException;
import exceptions.InvalidTeamException;
import exceptions.MissingLocationException;
import util.TextHelper;

// One reported rescue incident
public class RescueIncident implements Comparable<RescueIncident> {

    // Shared counter used to create the next incident ID
    private static int nextId = 1;

    private String incidentId;
    private Animal animal;
    private String location;
    private int numberOfAnimals;
    private boolean immediateDanger;
    private String locationRisk;
    private List<String> requiredEquipment = new ArrayList<String>();
    private List<String> requiredSkills = new ArrayList<String>();
    private String reporterContact;
    private int priorityScore;
    private PriorityLevel priorityLevel;
    private IncidentStatus status;
    private String assignedTeamId = "";

    // Constructor for a new report. The details array has 7 items:
    // animal type, condition, location, number of animals, immediate danger (yes/no),
    // special requirements (separated by ;) and reporter contact
    public RescueIncident(String[] details) {
        setDetails(details);
        this.incidentId = createId();
        this.status = IncidentStatus.REPORTED;
    }

    // Constructor used when an incident is loaded from the CSV file
    public RescueIncident(String incidentId, String[] details, int priorityScore,
                          PriorityLevel priorityLevel, IncidentStatus status, String assignedTeamId) {
        if (incidentId == null || !incidentId.matches("INC-\\d+")) {
            throw new InvalidInputException("Invalid incident ID: " + incidentId);
        }
        setDetails(details);
        checkPriority(priorityScore, priorityLevel);
        this.incidentId = incidentId;
        this.priorityScore = priorityScore;
        this.priorityLevel = priorityLevel;
        this.status = status;
        this.assignedTeamId = assignedTeamId == null ? "" : assignedTeamId;
        // keep the counter ahead of every ID we have seen
        updateNextId(Integer.parseInt(incidentId.substring(4)));
    }

    // Check every detail and store it
    private void setDetails(String[] details) {
        if (details == null || details.length != 7) {
            throw new InvalidInputException("An incident needs exactly 7 details");
        }
        // the Animal constructor checks the type and the condition
        this.animal = new Animal(details[0], details[1]);

        this.location = TextHelper.clean(details[2]);
        if (location.isEmpty()) {
            throw new MissingLocationException("The location is missing");
        }

        try {
            this.numberOfAnimals = Integer.parseInt(details[3].trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Number of animals must be a whole number");
        }
        if (numberOfAnimals < 1) {
            throw new InvalidInputException("Number of animals must be at least 1");
        }

        String danger = details[4].trim().toLowerCase();
        if (!danger.equals("yes") && !danger.equals("no")) {
            throw new InvalidInputException("Immediate danger must be yes or no");
        }
        this.immediateDanger = danger.equals("yes");

        this.requiredEquipment = TextHelper.splitList(TextHelper.clean(details[5]));

        this.reporterContact = TextHelper.clean(details[6]);
        if (!isValidContact(reporterContact)) {
            throw new InvalidInputException("Reporter contact must be a phone number or an email");
        }

        this.locationRisk = findLocationRisk(location);
        this.requiredSkills = findRequiredSkills(animal.getCondition());
    }

    // A phone number (9 to 12 digits) or a simple email address
    private static boolean isValidContact(String contact) {
        String phone = contact.replace(" ", "").replace("-", "");
        return phone.matches("\\+?[0-9]{9,12}") || contact.matches("[^@\\s]+@[^@\\s]+\\.[A-Za-z]+");
    }

    // Work out the risk of the place from simple keywords
    private static String findLocationRisk(String location) {
        String text = location.toLowerCase();
        String[] high = {"road", "highway", "rail", "drain", "river", "canal", "roof", "bridge"};
        String[] medium = {"park", "garden", "tree", "school", "market"};
        for (String word : high) {
            if (text.contains(word)) {
                return "HIGH";
            }
        }
        for (String word : medium) {
            if (text.contains(word)) {
                return "MEDIUM";
            }
        }
        return "LOW";
    }

    // The skill a team needs depends on the animal condition
    private static List<String> findRequiredSkills(String condition) {
        List<String> skills = new ArrayList<String>();
        if (condition.equals("injured")) {
            skills.add("first aid");
        } else if (condition.equals("trapped")) {
            skills.add("trapped rescue");
        } else if (condition.equals("displaced")) {
            skills.add("relocation");
        } else {
            skills.add("animal care");
        }
        return skills;
    }

    // Priority must be 0 to 100 and a level must be given
    private static void checkPriority(int score, PriorityLevel level) {
        if (score < 0 || score > 100) {
            throw new InvalidPriorityException("Priority score must be between 0 and 100: " + score);
        }
        if (level == null) {
            throw new InvalidPriorityException("Priority level is missing");
        }
    }

    // Create an ID like INC-001. synchronized so two threads never get the same ID.
    private static synchronized String createId() {
        String id = String.format("INC-%03d", nextId);
        nextId++;
        return id;
    }

    private static synchronized void updateNextId(int usedNumber) {
        if (usedNumber >= nextId) {
            nextId = usedNumber + 1;
        }
    }

    // Used in tests to start counting from a known number
    public static synchronized void setNextId(int number) {
        nextId = number;
    }

    // ---- methods from the class diagram (shared data, so synchronized) ----

    public synchronized void assignTeam(RescueTeam team) {
        if (team == null) {
            throw new InvalidTeamException("No team given");
        }
        if (!canBeAssigned()) {
            throw new InvalidInputException("Incident " + incidentId + " cannot be assigned (status "
                    + status + ")");
        }
        this.assignedTeamId = team.getTeamId();
        this.status = IncidentStatus.ASSIGNED;
    }

    public synchronized void updateStatus(IncidentStatus newStatus) {
        if (newStatus != IncidentStatus.IN_PROGRESS && newStatus != IncidentStatus.COMPLETED) {
            throw new InvalidInputException("A team can only set IN_PROGRESS or COMPLETED");
        }
        if (assignedTeamId.isEmpty()) {
            throw new InvalidInputException("Incident " + incidentId + " has no team yet");
        }
        if (status == IncidentStatus.COMPLETED) {
            throw new InvalidInputException("Incident " + incidentId + " is already completed");
        }
        this.status = newStatus;
    }

    public synchronized void markPending() {
        if (!canBeAssigned()) {
            throw new InvalidInputException("Incident " + incidentId + " cannot be set to pending");
        }
        this.status = IncidentStatus.PENDING_ASSIGNMENT;
    }

    public synchronized void recordPriority(int score, PriorityLevel level) {
        checkPriority(score, level);
        this.priorityScore = score;
        this.priorityLevel = level;
    }

    public synchronized boolean isCompleted() {
        return status == IncidentStatus.COMPLETED;
    }

    // An incident can get a team only while it is waiting for one
    public synchronized boolean canBeAssigned() {
        return status == IncidentStatus.REPORTED || status == IncidentStatus.PENDING_ASSIGNMENT;
    }

    // getters

    public String getIncidentId() {
        return incidentId;
    }

    public Animal getAnimal() {
        return animal;
    }

    public String getLocation() {
        return location;
    }

    public int getNumberOfAnimals() {
        return numberOfAnimals;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public String getLocationRisk() {
        return locationRisk;
    }

    public List<String> getRequiredEquipment() {
        return requiredEquipment;
    }

    public List<String> getRequiredSkills() {
        return requiredSkills;
    }

    public String getReporterContact() {
        return reporterContact;
    }

    public synchronized int getPriorityScore() {
        return priorityScore;
    }

    public synchronized PriorityLevel getPriorityLevel() {
        return priorityLevel;
    }

    public synchronized IncidentStatus getStatus() {
        return status;
    }

    public synchronized String getAssignedTeamId() {
        return assignedTeamId;
    }

    // Sort by priority level first (CRITICAL first), then by higher score
    @Override
    public int compareTo(RescueIncident other) {
        PriorityLevel mine = getPriorityLevel();
        PriorityLevel theirs = other.getPriorityLevel();
        if (mine != theirs) {
            if (mine == null) {
                return 1;
            }
            if (theirs == null) {
                return -1;
            }
            return mine.compareTo(theirs);
        }
        if (getPriorityScore() != other.getPriorityScore()) {
            return other.getPriorityScore() - getPriorityScore();
        }
        return incidentId.compareTo(other.incidentId);
    }

    // One line for the list view
    @Override
    public String toString() {
        return String.format("%-8s %-10s %-9s %-10s %-30s %-5d %-20s %s",
                incidentId, getPriorityLevel(), animal.getAnimalType(), animal.getCondition(),
                location, numberOfAnimals, getStatus(),
                getAssignedTeamId().isEmpty() ? "-" : getAssignedTeamId());
    }

    // Full details for the view screen
    public String getDetails() {
        StringBuilder text = new StringBuilder();
        text.append("Incident ID      : ").append(incidentId).append("\n");
        text.append("Animal           : ").append(animal.getAnimalType()).append(" (")
                .append(animal.getCondition()).append(")\n");
        text.append("Location         : ").append(location).append(" (risk ").append(locationRisk)
                .append(")\n");
        text.append("Animals          : ").append(numberOfAnimals).append("\n");
        text.append("Immediate danger : ").append(immediateDanger ? "Yes" : "No").append("\n");
        text.append("Equipment needed : ").append(TextHelper.joinList(requiredEquipment)).append("\n");
        text.append("Skills needed    : ").append(TextHelper.joinList(requiredSkills)).append("\n");
        text.append("Reporter contact : ").append(reporterContact).append("\n");
        text.append("Priority         : ").append(getPriorityLevel()).append(" (score ")
                .append(getPriorityScore()).append(")\n");
        text.append("Status           : ").append(getStatus()).append("\n");
        text.append("Assigned team    : ").append(getAssignedTeamId().isEmpty() ? "none" : getAssignedTeamId());
        return text.toString();
    }
}

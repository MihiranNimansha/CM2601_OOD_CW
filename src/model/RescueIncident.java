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

    // Limits for the details typed by the user
    public static final int MAX_LOCATION_LENGTH = 100;
    public static final int MAX_REQUIREMENTS_LENGTH = 100;
    public static final int MAX_ANIMALS = 100;

    // Shared counter used to create the next incident ID
    private static int nextId = 1;

    private String incidentId;
    private Animal animal;
    private String location;
    private int numberOfAnimals;
    private boolean immediateDanger;
    private RiskLevel locationRisk;
    private List<String> requiredEquipment = new ArrayList<String>();
    private List<Skill> requiredSkills = new ArrayList<Skill>();
    private String reporterContact;
    private int priorityScore;
    private PriorityLevel priorityLevel;
    private IncidentStatus status;
    private String assignedTeamId = "";

    // Constructor for a new report
    // animal type, condition, location, number of animals, immediate danger (yes/no)
    // special requirements and reporter contact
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
        // fromText checks the type and the condition
        this.animal = new Animal(AnimalType.fromText(details[0]), AnimalCondition.fromText(details[1]));

        checkLocation(details[2]);
        this.location = TextHelper.clean(details[2]);

        this.numberOfAnimals = parseNumberOfAnimals(details[3]);

        checkDanger(details[4]);
        this.immediateDanger = details[4].trim().equalsIgnoreCase("yes");

        checkRequirements(details[5]);
        this.requiredEquipment = TextHelper.splitList(TextHelper.clean(details[5]));

        checkContact(details[6]);
        this.reporterContact = TextHelper.clean(details[6]);

        this.locationRisk = findLocationRisk(location);
        this.requiredSkills = findRequiredSkills(animal.getCondition());
    }

    // Checks used by setDetails and by the console, so the rules are written only once
    public static void checkLocation(String text) {
        String clean = TextHelper.clean(text);
        if (clean.isEmpty()) {
            throw new MissingLocationException("The location is missing");
        }
        if (clean.length() > MAX_LOCATION_LENGTH) {
            throw new InvalidInputException("The location is too long (maximum "
                    + MAX_LOCATION_LENGTH + " characters)");
        }
        if (!clean.matches(".*[A-Za-z0-9].*")) {
            throw new InvalidInputException("The location must contain letters or numbers");
        }
    }

    // Turn the text into the number of animals (1 to 100)
    public static int parseNumberOfAnimals(String text) {
        int number;
        try {
            number = Integer.parseInt(text == null ? "" : text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Number of animals must be a whole number from 1 to "
                    + MAX_ANIMALS);
        }
        if (number < 1 || number > MAX_ANIMALS) {
            throw new InvalidInputException("Number of animals must be a whole number from 1 to "
                    + MAX_ANIMALS);
        }
        return number;
    }

    public static void checkDanger(String text) {
        String danger = text == null ? "" : text.trim().toLowerCase();
        if (!danger.equals("yes") && !danger.equals("no")) {
            throw new InvalidInputException("Immediate danger must be yes or no");
        }
    }

    public static void checkRequirements(String text) {
        if (text != null && text.trim().length() > MAX_REQUIREMENTS_LENGTH) {
            throw new InvalidInputException("The special requirements are too long (maximum "
                    + MAX_REQUIREMENTS_LENGTH + " characters)");
        }
    }

    public static void checkContact(String text) {
        String contact = TextHelper.clean(text);
        if (!isValidContact(contact)) {
            throw new InvalidInputException("Reporter contact must be a phone number "
                    + "(9 to 12 digits) or an email");
        }
    }

    // A phone number (9 to 12 digits) or a simple email address
    private static boolean isValidContact(String contact) {
        String phone = contact.replace(" ", "").replace("-", "");
        return phone.matches("\\+?[0-9]{9,12}") || contact.matches("[^@\\s]+@[^@\\s]+\\.[A-Za-z]+");
    }

    // Work out the risk of the place from simple keywords
    private static RiskLevel findLocationRisk(String location) {
        String text = location.toLowerCase();
        String[] high = {"road", "highway", "rail", "drain", "river", "canal", "roof", "bridge"};
        String[] medium = {"park", "garden", "tree", "school", "market"};
        for (String word : high) {
            if (text.contains(word)) {
                return RiskLevel.HIGH;
            }
        }
        for (String word : medium) {
            if (text.contains(word)) {
                return RiskLevel.MEDIUM;
            }
        }
        return RiskLevel.LOW;
    }

    // The skill a team needs depends on the animal condition
    private static List<Skill> findRequiredSkills(AnimalCondition condition) {
        List<Skill> skills = new ArrayList<Skill>();
        if (condition == AnimalCondition.INJURED) {
            skills.add(Skill.FIRST_AID);
        } else if (condition == AnimalCondition.TRAPPED) {
            skills.add(Skill.TRAPPED_RESCUE);
        } else if (condition == AnimalCondition.DISPLACED) {
            skills.add(Skill.RELOCATION);
        } else {
            skills.add(Skill.ANIMAL_CARE);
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

    // methods from the class diagram (shared data, synchronized)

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

    public RiskLevel getLocationRisk() {
        return locationRisk;
    }

    public List<String> getRequiredEquipment() {
        return requiredEquipment;
    }

    public List<Skill> getRequiredSkills() {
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

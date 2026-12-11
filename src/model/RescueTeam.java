package model;

import java.util.ArrayList;
import java.util.List;

import exceptions.InvalidTeamException;
import exceptions.TeamUnavailableException;
import util.TextHelper;

// A rescue team with its members, skills and equipment
public class RescueTeam {

    // Limits for the details typed by the user
    public static final int MAX_TEAM_ID_LENGTH = 10;
    public static final int MAX_ITEM_LENGTH = 30;
    public static final int MAX_INCIDENTS_LIMIT = 100;

    private String teamId;
    private List<TeamMember> members = new ArrayList<TeamMember>();
    private List<AnimalType> animalCategories = new ArrayList<AnimalType>();
    private List<Skill> skills = new ArrayList<Skill>();
    private List<Equipment> equipment = new ArrayList<Equipment>();
    private List<String> serviceAreas = new ArrayList<String>();
    private TeamStatus status = TeamStatus.AVAILABLE;
    private int maxIncidents;
    private int currentIncidents = 0;

    public RescueTeam(String teamId, List<AnimalType> animalCategories, List<Skill> skills, int maxIncidents) {
        // check the team information
        checkTeamId(teamId);
        checkCategories(animalCategories);
        checkSkills(skills);
        checkMaxIncidents(maxIncidents);

        this.teamId = teamId.trim();
        this.animalCategories.addAll(animalCategories);
        this.skills.addAll(skills);
        this.maxIncidents = maxIncidents;
    }

    // Checks used by the constructor and by the console, so the rules are written only once
    public static void checkTeamId(String teamId) {
        if (teamId == null || teamId.trim().isEmpty()) {
            throw new InvalidTeamException("Team ID cannot be empty");
        }
        if (teamId.contains(",") || teamId.contains(":") || teamId.contains(";")) {
            throw new InvalidTeamException("Team ID cannot contain , : or ;");
        }
        if (teamId.trim().length() > MAX_TEAM_ID_LENGTH) {
            throw new InvalidTeamException("Team ID is too long (maximum " + MAX_TEAM_ID_LENGTH
                    + " characters)");
        }
    }

    public static void checkCategories(List<AnimalType> animalCategories) {
        if (animalCategories == null || animalCategories.isEmpty()) {
            throw new InvalidTeamException("A team needs at least one animal category");
        }
    }

    public static void checkSkills(List<Skill> skills) {
        if (skills == null || skills.isEmpty()) {
            throw new InvalidTeamException("A team needs at least one skill");
        }
    }

    public static void checkMaxIncidents(int maxIncidents) {
        if (maxIncidents < 1 || maxIncidents > MAX_INCIDENTS_LIMIT) {
            throw new InvalidTeamException("Maximum incidents must be a whole number from 1 to "
                    + MAX_INCIDENTS_LIMIT);
        }
    }

    public void addMember(TeamMember member) {
        members.add(member);
    }

    public void addEquipment(Equipment item) {
        equipment.add(item);
    }

    // An area the team serves, for example Colombo
    public void addServiceArea(String area) {
        if (area != null && !area.trim().isEmpty()) {
            serviceAreas.add(area.trim().toLowerCase());
        }
    }

    public synchronized void setStatus(TeamStatus status) {
        this.status = status;
    }

    // Used after loading files, so the workload matches the assigned incidents
    public synchronized void setCurrentIncidents(int count) {
        this.currentIncidents = count;
        if (status != TeamStatus.UNAVAILABLE) {
            status = (currentIncidents >= maxIncidents) ? TeamStatus.ASSIGNED : TeamStatus.AVAILABLE;
        }
    }

    // A team is available if it is not unavailable and has room for one more incident
    public synchronized boolean isAvailable() {
        return status == TeamStatus.AVAILABLE && currentIncidents < maxIncidents;
    }

    public boolean canHandle(Animal animal) {
        for (AnimalType category : animalCategories) {
            if (animal.matchesCategory(category)) {
                return true;
            }
        }
        return false;
    }

    // The team must own every piece of equipment in the list
    public boolean hasEquipment(List<String> required) {
        for (String need : required) {
            boolean found = false;
            for (Equipment item : equipment) {
                if (item.matches(need)) {
                    found = true;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    // True if one of the team's service areas appears in the incident location
    public boolean servesLocation(String location) {
        if (location == null) {
            return false;
        }
        String text = location.toLowerCase();
        for (String area : serviceAreas) {
            if (text.contains(area)) {
                return true;
            }
        }
        return false;
    }

    // The team must have every skill in the list
    public boolean hasSkills(List<Skill> required) {
        return skills.containsAll(required);
    }

    // Take one more incident (synchronized, because many threads may call it)
    public synchronized void takeIncident() {
        if (!isAvailable()) {
            throw new TeamUnavailableException("Team " + teamId + " is not available");
        }
        currentIncidents++;
        if (currentIncidents >= maxIncidents) {
            status = TeamStatus.ASSIGNED;
        }
    }

    public synchronized void releaseIncident() {
        if (currentIncidents > 0) {
            currentIncidents--;
        }
        if (status == TeamStatus.ASSIGNED && currentIncidents < maxIncidents) {
            status = TeamStatus.AVAILABLE;
        }
    }

    // The team reports progress (the new status is already stored in the incident)
    public void reportProgress(RescueIncident incident) {
        boolean completed = incident.isCompleted();
        if (completed) {
            releaseIncident();
        }
    }

    // getters

    public String getTeamId() {
        return teamId;
    }

    public List<TeamMember> getMembers() {
        return members;
    }

    public List<AnimalType> getAnimalCategories() {
        return animalCategories;
    }

    public List<Skill> getSkills() {
        return skills;
    }

    public List<Equipment> getEquipment() {
        return equipment;
    }

    public List<String> getServiceAreas() {
        return serviceAreas;
    }

    public synchronized TeamStatus getStatus() {
        return status;
    }

    public int getMaxIncidents() {
        return maxIncidents;
    }

    public synchronized int getCurrentIncidents() {
        return currentIncidents;
    }

    // One line for the team list
    @Override
    public String toString() {
        List<String> equipmentTypes = new ArrayList<String>();
        for (Equipment item : equipment) {
            equipmentTypes.add(item.getType());
        }
        return String.format("%-6s %-12s %d/%d  animals: %s | skills: %s | equipment: %s | areas: %s",
                teamId, getStatus(), getCurrentIncidents(), maxIncidents,
                TextHelper.joinList(animalCategories), TextHelper.joinList(skills),
                TextHelper.joinList(equipmentTypes), TextHelper.joinList(serviceAreas));
    }
}

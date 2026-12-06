package service;

import java.util.ArrayList;
import java.util.List;

import model.RescueIncident;
import model.RescueTeam;

// Finds the rescue teams that suit an incident
public class TeamMatcher {

    // Extra points for a team that serves the area of the incident
    public static final int LOCATION_BONUS = 15;

    // Returns the suitable teams, best team first
    public List<RescueTeam> findSuitableTeams(RescueIncident incident, List<RescueTeam> teams) {
        List<RescueTeam> suitable = new ArrayList<RescueTeam>();
        List<Integer> scores = new ArrayList<Integer>();

        for (RescueTeam team : teams) {
            boolean available = team.isAvailable();
            boolean canHandle = team.canHandle(incident.getAnimal());
            boolean hasEquipment = team.hasEquipment(incident.getRequiredEquipment());
            boolean hasSkills = team.hasSkills(incident.getRequiredSkills());
            int score = scoreTeam(incident, team);

            if (available && canHandle && hasEquipment && hasSkills) {
                // put the team in the list so that higher scores come first
                int position = 0;
                while (position < scores.size() && scores.get(position) >= score) {
                    position++;
                }
                suitable.add(position, team);
                scores.add(position, score);
            }
        }
        return suitable;
    }


    // A team that serves the incident location gets a bonus, so a nearby team comes first.
    public int scoreTeam(RescueIncident incident, RescueTeam team) {
        int freePlaces = team.getMaxIncidents() - team.getCurrentIncidents();
        int score = freePlaces * 10 + team.getSkills().size();
        if (team.servesLocation(incident.getLocation())) {
            score += LOCATION_BONUS;
        }
        return score;
    }
}

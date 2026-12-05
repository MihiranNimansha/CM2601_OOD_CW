package model;

import java.io.IOException;

import exceptions.InvalidTeamException;
import service.IncidentManager;

// The coordinator who registers teams, assigns teams and creates reports
public class RescueCoordinator extends Person {

    private String coordinatorId;
    private IncidentManager manager;

    public RescueCoordinator(String name, String contactNumber, String coordinatorId,
                             IncidentManager manager) {
        super(name, contactNumber);
        this.coordinatorId = coordinatorId;
        this.manager = manager;
    }


    public void registerTeam(RescueTeam team) throws IOException {
        boolean registered = manager.registerTeam(team);
        if (!registered) {
            throw new InvalidTeamException("Team ID already exists: " + team.getTeamId());
        }
    }


    public void assignTeam(RescueIncident incident, RescueTeam team) throws IOException {
        manager.assignTeam(incident, team);
    }


    public String generateReport() throws IOException {
        return manager.generateReport();
    }

    @Override
    public String getRole() {
        return "Rescue Coordinator";
    }
}

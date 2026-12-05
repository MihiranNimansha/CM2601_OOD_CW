package service;

import java.util.ArrayList;
import java.util.List;

import model.PriorityLevel;
import model.RescueIncident;
import model.RescueTeam;

// A thread that works on one incident. It can either calculate the priority
// or search for suitable teams.
public class IncidentProcessor extends Thread {

    private String incidentId;
    private IncidentManager manager;
    private TaskType task;
    private List<RescueTeam> suitableTeams = new ArrayList<RescueTeam>();
    private RuntimeException error = null;

    // Default task is to calculate the priority
    public IncidentProcessor(String incidentId, IncidentManager manager) {
        this(incidentId, manager, TaskType.CALCULATE_PRIORITY);
    }

    public IncidentProcessor(String incidentId, IncidentManager manager, TaskType task) {
        this.incidentId = incidentId;
        this.manager = manager;
        this.task = task;
    }

    // This runs in its own thread after start() is called
    @Override
    public void run() {
        try {
            RescueIncident incident = manager.findIncident(incidentId);
            if (task == TaskType.CALCULATE_PRIORITY) {
                PriorityCalculator calculator = new PriorityCalculator();
                int score = calculator.calculateScore(incident);
                PriorityLevel level = calculator.classify(score);
                incident.recordPriority(score, level);
            } else {
                TeamMatcher matcher = new TeamMatcher();
                suitableTeams = matcher.findSuitableTeams(incident, manager.getTeams());   
            }
        } catch (RuntimeException e) {
            // a thread cannot throw to the caller, so we keep the error for the manager
            error = e;
        }
    }

    public List<RescueTeam> getSuitableTeams() {
        return suitableTeams;
    }

    public RuntimeException getError() {
        return error;
    }
}

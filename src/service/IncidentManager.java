package service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import exceptions.DuplicateIncidentException;
import exceptions.InvalidInputException;
import exceptions.InvalidTeamException;
import exceptions.MissingEquipmentException;
import exceptions.TeamUnavailableException;
import model.IncidentStatus;
import model.RescueIncident;
import model.RescueTeam;
import util.AppLogger;

// The main class that controls incidents and teams
public class IncidentManager {

    private List<RescueIncident> incidents = new ArrayList<RescueIncident>();
    private List<RescueTeam> teams = new ArrayList<RescueTeam>();
    private FileManager fileManager;

    // Uses the normal data files
    public IncidentManager() {
        this(new FileManager("data/incidents.csv", "data/teams.csv"));
    }

    // Uses the given file manager (the tests use this one)
    public IncidentManager(FileManager fileManager) {
        this.fileManager = fileManager;
    }

    //  Loading

    public void loadTeams() throws IOException {
        teams = fileManager.loadTeams();
        updateTeamWorkloads();
    }

    public void loadIncidents() throws IOException {
        incidents = fileManager.loadIncidents();
        updateTeamWorkloads();
    }

    // Count the active incidents of each team, so the workload is correct after loading
    private void updateTeamWorkloads() {
        for (RescueTeam team : teams) {
            int count = 0;
            for (RescueIncident incident : incidents) {
                boolean active = !incident.isCompleted();
                if (active && incident.getAssignedTeamId().equals(team.getTeamId())) {
                    count++;
                }
            }
            team.setCurrentIncidents(count);
        }
    }

    // If saving fails, go back to what is in the file
    private void restoreFromFile() {
        try {
            incidents = fileManager.loadIncidents();
            updateTeamWorkloads();
        } catch (IOException | RuntimeException e) {
            // the file cannot be read either, so we keep the data in memory
        }
    }

    // Wait for a thread to finish
    private void waitFor(Thread thread) {
        try {
            thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InvalidInputException("The work was interrupted");
        }
    }

    //  Report Incident

    public synchronized RescueIncident reportIncident(String[] details) throws IOException {
        RescueIncident incident = new RescueIncident(details);
        for (RescueIncident old : incidents) {
            if (old.getIncidentId().equals(incident.getIncidentId())) {
                throw new DuplicateIncidentException("Duplicate incident ID " + incident.getIncidentId());
            }
        }
        incidents.add(incident);
        try {
            IncidentProcessor processor = new IncidentProcessor(incident.getIncidentId(), this);
            processor.start();
            waitFor(processor);
            if (processor.getError() != null) {
                throw processor.getError();
            }
            fileManager.saveIncident(incident);
            AppLogger.info("Incident " + incident.getIncidentId() + " reported, priority "
                    + incident.getPriorityLevel() + " (" + incident.getPriorityScore() + ")");
        } catch (IOException | RuntimeException e) {
            incidents.remove(incident); // do not keep an incident that was not saved
            throw e;
        }
        return incident;
    }

    //  View Incident

    public List<RescueIncident> getIncidentsByPriority() throws IOException {
        incidents = fileManager.loadIncidents();
        updateTeamWorkloads();
        List<RescueIncident> sorted = new ArrayList<RescueIncident>(incidents);
        Collections.sort(sorted);
        return sorted;
    }

    public RescueIncident findIncident(String id) {
        if (id != null) {
            for (RescueIncident incident : incidents) {
                if (incident.getIncidentId().equalsIgnoreCase(id.trim())) {
                    return incident;
                }
            }
        }
        throw new InvalidInputException("No incident found with ID: " + id);
    }

    //  Register Rescue Team 

    // Returns false if the team ID already exists
    public synchronized boolean registerTeam(RescueTeam team) throws IOException {
        if (team == null) {
            throw new InvalidTeamException("No team given");
        }
        if (team.getMembers().isEmpty()) {
            throw new InvalidTeamException("A team needs at least one member");
        }
        for (RescueTeam old : getTeams()) {
            if (old.getTeamId().equalsIgnoreCase(team.getTeamId())) {
                return false;
            }
        }
        fileManager.saveTeam(team);
        teams.add(team);
        AppLogger.info("Team " + team.getTeamId() + " registered");
        return true;
    }

    public List<RescueTeam> getTeams() {
        return new ArrayList<RescueTeam>(teams);
    }

    public RescueTeam findTeam(String teamId) {
        for (RescueTeam team : teams) {
            if (team.getTeamId().equalsIgnoreCase(teamId)) {
                return team;
            }
        }
        throw new InvalidTeamException("No team found with ID: " + teamId);
    }

    // Search Available Teams (SD4a) and Assign Rescue Team

    // Finds suitable teams. If there are none, the incident is marked Pending Assignment.
    public List<RescueTeam> searchAvailableTeams(RescueIncident incident) throws IOException {
        if (!incident.canBeAssigned()) {
            throw new InvalidInputException("Incident " + incident.getIncidentId()
                    + " already has a team or is closed");
        }
        IncidentProcessor processor = new IncidentProcessor(incident.getIncidentId(), this,
                TaskType.SEARCH_TEAMS);
        processor.start();
        waitFor(processor);
        if (processor.getError() != null) {
            throw processor.getError();
        }
        List<RescueTeam> suitable = processor.getSuitableTeams();
        if (suitable.isEmpty()) {
            incident.markPending();
            fileManager.saveStatus(incident);
            AppLogger.info("Incident " + incident.getIncidentId()
                    + " has no suitable team, marked Pending Assignment");
        } else {
            AppLogger.info(suitable.size() + " suitable team(s) found for incident " + incident.getIncidentId());
        }
        return suitable;
    }

    public synchronized void assignTeam(RescueIncident incident, RescueTeam team) throws IOException {
        if (incident == null || team == null) {
            throw new InvalidInputException("An incident and a team are needed");
        }
        if (!team.isAvailable()) {
            throw new TeamUnavailableException("Team " + team.getTeamId() + " is not available");
        }
        if (!team.hasEquipment(incident.getRequiredEquipment())) {
            throw new MissingEquipmentException("Team " + team.getTeamId()
                    + " does not have the equipment this incident needs");
        }
        try {
            incident.assignTeam(team);
            team.takeIncident();
            fileManager.saveAssignment(incident);
            AppLogger.info("Team " + team.getTeamId() + " assigned to incident " + incident.getIncidentId());
        } catch (IOException e) {
            restoreFromFile();
            throw e;
        }
    }

    //  Update Incident Status

    public synchronized void updateStatus(String id, IncidentStatus status) throws IOException {
        RescueIncident incident = findIncident(id);
        incident.updateStatus(status);
        RescueTeam team = findTeam(incident.getAssignedTeamId());
        team.reportProgress(incident, status);
        try {
            fileManager.saveStatus(incident);
            AppLogger.info("Incident " + incident.getIncidentId() + " status changed to " + status);
        } catch (IOException e) {
            restoreFromFile();
            throw e;
        }
    }

    //  Generate Rescue Report

    public String generateReport() throws IOException {
        List<RescueIncident> all = fileManager.loadIncidents();
        int completed = 0;
        for (RescueIncident incident : all) {
            if (incident.isCompleted()) {
                completed++;
            }
        }
        String report = fileManager.writeReport(all);
        AppLogger.info("Rescue report generated (" + completed + " completed, "
                + (all.size() - completed) + " pending)");
        return report + "\n(" + completed + " completed, " + (all.size() - completed) + " pending)";
    }

    // Concurrency

    // Read a batch file of incoming reports
    public List<String[]> loadReportBatch(String path) throws IOException {
        return fileManager.loadReportBatch(path);
    }

    // Send many reports at once, one thread for each report
    public List<String> reportBatch(List<String[]> reports) {
        List<ReportTask> tasks = new ArrayList<ReportTask>();
        for (int i = 0; i < reports.size(); i++) {
            ReportTask task = new ReportTask(this, reports.get(i), i + 1);
            tasks.add(task);
            task.start();
        }
        // wait in a second loop, so all the threads run at the same time
        List<String> results = new ArrayList<String>();
        for (ReportTask task : tasks) {
            waitFor(task);
            results.add(task.getResult());
        }
        AppLogger.info("Batch of " + reports.size() + " reports processed");
        return results;
    }

    // Search teams for every waiting incident at the same time
    public List<String> searchTeamsForWaitingIncidents() throws IOException {
        List<RescueIncident> waiting = new ArrayList<RescueIncident>();
        List<IncidentProcessor> processors = new ArrayList<IncidentProcessor>();
        for (RescueIncident incident : incidents) {
            if (incident.canBeAssigned()) {
                IncidentProcessor processor = new IncidentProcessor(incident.getIncidentId(), this,
                        TaskType.SEARCH_TEAMS);
                waiting.add(incident);
                processors.add(processor);
                processor.start();
            }
        }
        List<String> results = new ArrayList<String>();
        for (int i = 0; i < processors.size(); i++) {
            waitFor(processors.get(i));
            RescueIncident incident = waiting.get(i);
            List<RescueTeam> suitable = processors.get(i).getSuitableTeams();
            if (suitable.isEmpty()) {
                incident.markPending();
                fileManager.saveStatus(incident);
                results.add(incident.getIncidentId() + ": no suitable team, marked Pending Assignment");
            } else {
                StringBuilder names = new StringBuilder();
                for (RescueTeam team : suitable) {
                    names.append(team.getTeamId()).append(" ");
                }
                results.add(incident.getIncidentId() + ": suitable teams " + names.toString().trim());
            }
        }
        AppLogger.info("Teams searched for " + processors.size() + " waiting incident(s)");
        return results;
    }

    // Calculate the priority of every incident at the same time
    public int recalculatePriorities() throws IOException {
        List<IncidentProcessor> processors = new ArrayList<IncidentProcessor>();
        for (RescueIncident incident : incidents) {
            IncidentProcessor processor = new IncidentProcessor(incident.getIncidentId(), this);
            processors.add(processor);
            processor.start();
        }
        for (IncidentProcessor processor : processors) {
            waitFor(processor);
            if (processor.getError() != null) {
                throw processor.getError();
            }
        }
        for (RescueIncident incident : incidents) {
            fileManager.saveStatus(incident);
        }
        AppLogger.info("Priorities recalculated for " + processors.size() + " incident(s)");
        return processors.size();
    }
}

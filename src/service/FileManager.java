package service;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import exceptions.DuplicateIncidentException;
import exceptions.InvalidCsvDataException;
import exceptions.RescueException;
import model.AnimalType;
import model.Equipment;
import model.IncidentStatus;
import model.PriorityLevel;
import model.RescueIncident;
import model.RescueTeam;
import model.Skill;
import model.TeamMember;
import model.TeamRole;
import model.TeamStatus;
import util.TextHelper;

// Reads and writes the CSV files and the report
public class FileManager {

    private static final String INCIDENT_HEADER = "incidentId,animalType,condition,location,"
            + "numberOfAnimals,immediateDanger,specialRequirements,reporterContact,"
            + "priorityScore,priorityLevel,status,assignedTeamId";
    private static final String TEAM_HEADER = "teamId,members,animalCategories,skills,"
            + "equipment,status,maxIncidents,serviceAreas";

    private String incidentFile;
    private String teamFile;
    private String reportFile;

    public FileManager(String incidentFile, String teamFile) {
        this.incidentFile = incidentFile;
        this.teamFile = teamFile;
        // the report is saved in the same folder as the incident file
        File folder = new File(incidentFile).getParentFile();
        this.reportFile = (folder == null ? "" : folder.getPath() + File.separator) + "rescue_report.txt";
    }

    // Loading

    // Read all incidents from the CSV file
    public List<RescueIncident> loadIncidents() throws IOException {
        List<RescueIncident> incidents = new ArrayList<RescueIncident>();
        File file = new File(incidentFile);
        if (!file.exists()) {
            return incidents; // first run, nothing saved yet
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty() || line.startsWith("incidentId")) {
                    continue; // skip empty lines and the header
                }
                RescueIncident incident = readIncident(line, lineNumber);
                for (RescueIncident old : incidents) {
                    if (old.getIncidentId().equals(incident.getIncidentId())) {
                        throw new DuplicateIncidentException("Line " + lineNumber
                                + ": duplicate incident ID " + incident.getIncidentId());
                    }
                }
                incidents.add(incident);
            }
        }
        return incidents;
    }

    // Turn one CSV line into an incident
    private RescueIncident readIncident(String line, int lineNumber) {
        String[] c = line.split(",", -1);
        if (c.length != 12) {
            throw new InvalidCsvDataException("Line " + lineNumber + ": expected 12 columns but found "
                    + c.length);
        }
        try {
            String[] details = {c[1], c[2], c[3], c[4], c[5], c[6], c[7]};
            int score = Integer.parseInt(c[8].trim());
            PriorityLevel level = PriorityLevel.valueOf(c[9].trim().toUpperCase());
            IncidentStatus status = IncidentStatus.valueOf(c[10].trim().toUpperCase());
            return new RescueIncident(c[0].trim(), details, score, level, status, c[11].trim());
        } catch (NumberFormatException e) {
            throw new InvalidCsvDataException("Line " + lineNumber + ": a number is not valid");
        } catch (RescueException e) {
            throw new InvalidCsvDataException("Line " + lineNumber + ": " + e.getMessage());
        } catch (IllegalArgumentException e) {
            throw new InvalidCsvDataException("Line " + lineNumber + ": invalid priority level or status");
        }
    }

    // Read all rescue teams from the CSV file
    public List<RescueTeam> loadTeams() throws IOException {
        List<RescueTeam> teams = new ArrayList<RescueTeam>();
        File file = new File(teamFile);
        if (!file.exists()) {
            return teams;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty() || line.startsWith("teamId")) {
                    continue;
                }
                RescueTeam team = readTeam(line, lineNumber);
                for (RescueTeam old : teams) {
                    if (old.getTeamId().equals(team.getTeamId())) {
                        throw new InvalidCsvDataException("Line " + lineNumber + ": duplicate team ID "
                                + team.getTeamId());
                    }
                }
                teams.add(team);
            }
        }
        return teams;
    }

    // Turn one CSV line into a team
    private RescueTeam readTeam(String line, int lineNumber) {
        String[] c = line.split(",", -1);
        if (c.length != 8) {
            throw new InvalidCsvDataException("Line " + lineNumber + ": expected 8 columns but found "
                    + c.length);
        }
        try {
            RescueTeam team = new RescueTeam(c[0].trim(),
                    AnimalType.fromTexts(TextHelper.splitList(c[2])),
                    Skill.fromTexts(TextHelper.splitList(c[3])), Integer.parseInt(c[6].trim()));
            // members are written as id:name:contact:role
            for (String item : TextHelper.splitList(c[1])) {
                String[] part = item.split(":");
                if (part.length != 4) {
                    throw new InvalidCsvDataException("Line " + lineNumber + ": member '" + item
                            + "' must be id:name:contact:role");
                }
                team.addMember(new TeamMember(part[1], part[2], part[0], TeamRole.fromText(part[3])));
            }
            if (team.getMembers().isEmpty()) {
                throw new InvalidCsvDataException("Line " + lineNumber + ": a team needs at least one member");
            }
            // equipment is written as id:name:type
            for (String item : TextHelper.splitList(c[4])) {
                String[] part = item.split(":");
                if (part.length != 3) {
                    throw new InvalidCsvDataException("Line " + lineNumber + ": equipment '" + item
                            + "' must be id:name:type");
                }
                team.addEquipment(new Equipment(part[0], part[1], part[2]));
            }
            team.setStatus(TeamStatus.valueOf(c[5].trim().toUpperCase()));
            // service areas are written as area;area
            for (String area : TextHelper.splitList(c[7])) {
                team.addServiceArea(area);
            }
            return team;
        } catch (NumberFormatException e) {
            throw new InvalidCsvDataException("Line " + lineNumber + ": maximum incidents is not a number");
        } catch (InvalidCsvDataException e) {
            throw e;
        } catch (RescueException e) {
            throw new InvalidCsvDataException("Line " + lineNumber + ": " + e.getMessage());
        } catch (IllegalArgumentException e) {
            throw new InvalidCsvDataException("Line " + lineNumber + ": invalid team status");
        }
    }

    // Read a batch file of incoming reports (7 columns per line)
    public List<String[]> loadReportBatch(String path) throws IOException {
        List<String[]> reports = new ArrayList<String[]>();
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("animalType")) {
                    continue;
                }
                reports.add(line.split(",", -1));
            }
        }
        return reports;
    }

    // Saving

    // Add a new incident to the file
    public synchronized void saveIncident(RescueIncident incident) throws IOException {
        writeRow(incidentFile, INCIDENT_HEADER, incident.getIncidentId(), incidentToCsv(incident), true);
    }

    // Save the team assignment (the incident row is updated)
    public synchronized void saveAssignment(RescueIncident incident) throws IOException {
        writeRow(incidentFile, INCIDENT_HEADER, incident.getIncidentId(), incidentToCsv(incident), false);
    }

    // Save a status change (the incident row is updated)
    public synchronized void saveStatus(RescueIncident incident) throws IOException {
        writeRow(incidentFile, INCIDENT_HEADER, incident.getIncidentId(), incidentToCsv(incident), false);
    }

    // Save a team (added if new, updated if it already exists)
    public synchronized void saveTeam(RescueTeam team) throws IOException {
        writeRow(teamFile, TEAM_HEADER, team.getTeamId(), teamToCsv(team), false);
    }

    // Write the rescue report to a file and return the text
    public synchronized String writeReport(List<RescueIncident> incidents) throws IOException {
        StringBuilder completed = new StringBuilder();
        StringBuilder pending = new StringBuilder();
        int completedCount = 0;
        int pendingCount = 0;
        for (RescueIncident incident : incidents) {
            if (incident.isCompleted()) {
                completed.append(incident).append("\n");
                completedCount++;
            } else {
                pending.append(incident).append("\n");
                pendingCount++;
            }
        }

        StringBuilder report = new StringBuilder();
        report.append("URBAN WILDLIFE RESCUE REPORT\n");
        report.append("Generated: ").append(new Date()).append("\n\n");
        report.append("Completed incidents: ").append(completedCount).append("\n");
        report.append(completed);
        report.append("\nPending incidents: ").append(pendingCount).append("\n");
        report.append(pending);

        File file = new File(reportFile);
        makeFolder(file);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(report.toString());
        }
        return report.toString();
    }

    // Helper methods

    // Add a row to a CSV file, or replace the row with the same key
    // If mustBeNew is true and the key is already in the file, it is a duplicate
    private void writeRow(String path, String header, String key, String row, boolean mustBeNew)
            throws IOException {
        File file = new File(path);
        makeFolder(file);

        // read the old lines
        List<String> lines = new ArrayList<String>();
        if (file.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.trim().isEmpty()) {
                        lines.add(line);
                    }
                }
            }
        }
        String firstColumn = header.substring(0, header.indexOf(','));
        if (lines.isEmpty() || !lines.get(0).startsWith(firstColumn)) {
            lines.add(0, header);
        }

        // look for the key
        int found = -1;
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).startsWith(key + ",")) {
                found = i;
            }
        }
        if (found >= 0 && mustBeNew) {
            throw new DuplicateIncidentException("ID " + key + " is already in the file");
        }
        if (found >= 0) {
            lines.set(found, row);
        } else {
            lines.add(row);
        }

        // write everything back
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }
    }

    // Create the folder of a file if it is missing
    private void makeFolder(File file) {
        File folder = file.getParentFile();
        if (folder != null && !folder.exists()) {
            folder.mkdirs();
        }
    }

    private String incidentToCsv(RescueIncident i) {
        return i.getIncidentId() + "," + i.getAnimal().getAnimalType() + "," + i.getAnimal().getCondition()
                + "," + i.getLocation() + "," + i.getNumberOfAnimals() + ","
                + (i.isImmediateDanger() ? "yes" : "no") + ","
                + TextHelper.joinList(i.getRequiredEquipment()) + "," + i.getReporterContact() + ","
                + i.getPriorityScore() + "," + i.getPriorityLevel() + "," + i.getStatus() + ","
                + i.getAssignedTeamId();
    }

    private String teamToCsv(RescueTeam t) {
        List<String> members = new ArrayList<String>();
        for (TeamMember m : t.getMembers()) {
            members.add(m.getMemberId() + ":" + m.getName() + ":" + m.getContactNumber() + ":"
                    + m.getMemberRole());
        }
        List<String> equipment = new ArrayList<String>();
        for (Equipment e : t.getEquipment()) {
            equipment.add(e.getEquipmentId() + ":" + e.getName() + ":" + e.getType());
        }
        // an assigned team is saved as AVAILABLE, because the workload is worked out when loading
        TeamStatus status = (t.getStatus() == TeamStatus.UNAVAILABLE) ? TeamStatus.UNAVAILABLE
                : TeamStatus.AVAILABLE;
        return t.getTeamId() + "," + TextHelper.joinList(members) + ","
                + TextHelper.joinList(t.getAnimalCategories()) + "," + TextHelper.joinList(t.getSkills())
                + "," + TextHelper.joinList(equipment) + "," + status + "," + t.getMaxIncidents() + ","
                + TextHelper.joinList(t.getServiceAreas());
    }
}

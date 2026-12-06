package service;

import java.io.IOException;

import model.RescueIncident;

// A thread that sends one incoming report to the manager
public class ReportTask extends Thread {

    private IncidentManager manager;
    private String[] details;
    private int rowNumber;
    private String result = "not finished";

    public ReportTask(IncidentManager manager, String[] details, int rowNumber) {
        this.manager = manager;
        this.details = details;
        this.rowNumber = rowNumber;
    }

    @Override
    public void run() {
        try {
            RescueIncident incident = manager.reportIncident(details);
            result = "Report " + rowNumber + ": saved as " + incident.getIncidentId() + " ("
                    + incident.getPriorityLevel() + ", score " + incident.getPriorityScore() + ")";
        } catch (IOException e) {
            result = "Report " + rowNumber + ": could not save - " + e.getMessage();
        } catch (IllegalArgumentException e) {
            result = "Report " + rowNumber + ": rejected - " + e.getMessage();
        }
    }

    public String getResult() {
        return result;
    }
}

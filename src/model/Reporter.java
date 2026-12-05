package model;

import java.io.IOException;

import exceptions.InvalidInputException;
import service.IncidentManager;

// A member of the public or a staff member who reports an incident
public class Reporter extends Person {

    private ReporterType reporterType;
    private IncidentManager manager;

    public Reporter(String name, String contactNumber, ReporterType reporterType,
                    IncidentManager manager) {
        super(name, contactNumber);
        if (reporterType == null) {
            throw new InvalidInputException("Reporter type must be public or staff");
        }
        this.reporterType = reporterType;
        this.manager = manager;
    }

    // Send the report to the manager
    public RescueIncident submitReport(String[] details) throws IOException {
        return manager.reportIncident(details);
    }

    @Override
    public String getRole() {
        return "Reporter (" + reporterType + ")";
    }
}

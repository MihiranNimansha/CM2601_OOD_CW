import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import exceptions.DuplicateIncidentException;
import exceptions.InvalidCsvDataException;
import exceptions.RescueException;
import model.AnimalType;
import model.IncidentStatus;
import model.PriorityLevel;
import model.RescueIncident;
import model.RescueTeam;
import model.Skill;
import model.TeamMember;
import model.TeamRole;
import service.FileManager;

// File integrity tests: CSV files are saved, loaded and checked
public class FileManagerTest {

    private static final String INCIDENT_HEADER = "incidentId,animalType,condition,location,numberOfAnimals,"
            + "immediateDanger,specialRequirements,reporterContact,priorityScore,priorityLevel,status,"
            + "assignedTeamId\n";
    private static final String TEAM_HEADER =
            "teamId,members,animalCategories,skills,equipment,status,maxIncidents,serviceAreas\n";
    private static final String GOOD_TEAM_LINE =
            "T001,M1:Nimal:0771234567:Team Leader,bird,first aid,E1:Net:net,AVAILABLE,2,colombo\n";
    private static final String GOOD_INCIDENT_LINE =
            "INC-001,bird,injured,Galle Road,2,yes,none,0771112233,88,CRITICAL,REPORTED,\n";

    private FileManager files;

    @Before
    public void setUp() {
        TestData.prepare();
        RescueIncident.setNextId(1);
        files = TestData.newFileManager("files");
    }

    @After
    public void tearDown() {
        TestData.cleanUp();
    }

    // A saved incident (mammal, trapped, 3 animals)
    private RescueIncident saveAnIncident() throws IOException {
        RescueIncident incident = new RescueIncident(TestData.details("mammal", "trapped", "Drain Lane, Ragama",
                "3", "yes", "net;animal carrier", "nimal@mail.com"));
        incident.recordPriority(79, PriorityLevel.CRITICAL);
        files.saveIncident(incident);
        return incident;
    }

    // Write an incidents file with these lines and check that loading it is rejected
    private void assertIncidentFileRejected(String folder, String lines, Class<? extends RescueException> expected)
            throws IOException {
        TestData.writeText(TestData.TEST_FOLDER + "/" + folder + "/incidents.csv", INCIDENT_HEADER + lines);
        FileManager bad = new FileManager(TestData.TEST_FOLDER + "/" + folder + "/incidents.csv",
                TestData.TEST_FOLDER + "/" + folder + "/teams.csv");
        try {
            bad.loadIncidents();
            fail("The incidents file in '" + folder + "' should be rejected");
        } catch (RescueException e) {
            assertTrue("Wrong exception: " + e, expected.isInstance(e));
        }
    }

    // Write a teams file with these lines and check that loading it is rejected
    private void assertTeamFileRejected(String folder, String lines) throws IOException {
        TestData.writeText(TestData.TEST_FOLDER + "/" + folder + "/teams.csv", TEAM_HEADER + lines);
        FileManager bad = new FileManager(TestData.TEST_FOLDER + "/" + folder + "/incidents.csv",
                TestData.TEST_FOLDER + "/" + folder + "/teams.csv");
        try {
            bad.loadTeams();
            fail("The teams file in '" + folder + "' should be rejected");
        } catch (InvalidCsvDataException e) {
            // expected
        }
    }

    // F01: save, load back, update the same row, reject a duplicate ID
    @Test
    public void incidentsAreSavedLoadedBackAndUpdatedInTheSameRow() throws Exception {
        RescueIncident incident = saveAnIncident();
        List<RescueIncident> loaded = files.loadIncidents();
        RescueIncident back = loaded.get(0);
        assertEquals(1, loaded.size());
        assertEquals(incident.getIncidentId(), back.getIncidentId());
        assertEquals(AnimalType.MAMMAL, back.getAnimal().getAnimalType());
        assertEquals(3, back.getNumberOfAnimals());
        assertTrue(back.isImmediateDanger());
        assertEquals(2, back.getRequiredEquipment().size());
        assertEquals(79, back.getPriorityScore());
        assertEquals(PriorityLevel.CRITICAL, back.getPriorityLevel());
        assertEquals("nimal@mail.com", back.getReporterContact());
        assertFalse(back.getLocation().contains(",")); // a comma would break the CSV line

        incident.assignTeam(TestData.makeTeam("T001", TestData.list("mammal"), TestData.list("trapped rescue"), 2,
                "net", "animal carrier"));
        files.saveAssignment(incident);
        incident.updateStatus(IncidentStatus.COMPLETED);
        files.saveStatus(incident);
        loaded = files.loadIncidents();
        assertEquals(1, loaded.size());
        assertEquals(IncidentStatus.COMPLETED, loaded.get(0).getStatus());
        assertEquals("T001", loaded.get(0).getAssignedTeamId());

        try {
            files.saveIncident(incident);
            fail("Saving an incident with an existing ID should be rejected");
        } catch (DuplicateIncidentException e) {
            // expected
        }
    }

    // F02 [6d]: teams with members, skills, equipment and service areas
    @Test
    public void teamsAreSavedAndLoadedBackWithAllTheirDetails() throws Exception {
        RescueTeam team = TestData.makeTeam("T001", TestData.list("mammal"), TestData.list("trapped rescue"), 2,
                "net", "animal carrier");
        team.addMember(new TeamMember("Kasun Silva", "0712345678", "M2", TeamRole.RESCUER));
        team.addServiceArea("Colombo");
        team.addServiceArea("Gampaha");
        files.saveTeam(team);
        files.saveTeam(team); // saving again must update the team, not add it again

        List<RescueTeam> teams = files.loadTeams();
        RescueTeam back = teams.get(0);
        assertEquals(1, teams.size());
        assertEquals(2, back.getMembers().size());
        assertEquals(2, back.getEquipment().size());
        assertTrue(back.getSkills().contains(Skill.TRAPPED_RESCUE));
        assertEquals(2, back.getMaxIncidents());
        assertTrue(back.getAnimalCategories().contains(AnimalType.MAMMAL));
        assertEquals(2, back.getServiceAreas().size());
        assertTrue(back.servesLocation("Gampaha Garden"));
    }

    // F03 [6a] [6b] [6e] [6f]: damaged incident files
    @Test
    public void damagedIncidentFilesAreRejected() throws Exception {
        assertIncidentFileRejected("dup", GOOD_INCIDENT_LINE + GOOD_INCIDENT_LINE,
                DuplicateIncidentException.class);
        assertIncidentFileRejected("cols", "INC-001,bird,injured\n", InvalidCsvDataException.class);
        assertIncidentFileRejected("num",
                "INC-001,bird,injured,Galle Road,two,yes,none,0771112233,88,CRITICAL,REPORTED,\n",
                InvalidCsvDataException.class);
        assertIncidentFileRejected("level",
                "INC-001,bird,injured,Galle Road,2,yes,none,0771112233,88,SUPER,REPORTED,\n",
                InvalidCsvDataException.class);
        assertIncidentFileRejected("score",
                "INC-001,bird,injured,Galle Road,2,yes,none,0771112233,500,CRITICAL,REPORTED,\n",
                InvalidCsvDataException.class);
        assertIncidentFileRejected("animal",
                "INC-001,dragon,injured,Galle Road,2,yes,none,0771112233,88,CRITICAL,REPORTED,\n",
                InvalidCsvDataException.class);
    }

    // F04 [6d] [6f]: damaged team files
    @Test
    public void damagedTeamFilesAreRejected() throws Exception {
        assertTeamFileRejected("t1", "T001,M1:Nimal:0771234567:Team Leader,bird,first aid,E1:Net:net,AVAILABLE,0,colombo\n");
        assertTeamFileRejected("t2", GOOD_TEAM_LINE + GOOD_TEAM_LINE);
        assertTeamFileRejected("t3", "T001,none,bird,first aid,E1:Net:net,AVAILABLE,2,colombo\n");
        assertTeamFileRejected("t4", "T001,M1:Nimal:0771234567:Team Leader,bird,first aid,E1:Net:net,AVAILABLE,2\n");
        assertTeamFileRejected("t5", "T001,M1:Nimal:0771234567:Team Leader,bird,flying,E1:Net:net,AVAILABLE,2,colombo\n");
        assertTeamFileRejected("t6", "T001,M1:Nimal:0771234567:Boss,bird,first aid,E1:Net:net,AVAILABLE,2,colombo\n");
    }

    // F05 [6g]: missing file, read and write failures, report file and batch file
    @Test
    public void missingFilesFailuresReportAndBatchFilesWork() throws Exception {
        FileManager missing = new FileManager(TestData.TEST_FOLDER + "/none/incidents.csv",
                TestData.TEST_FOLDER + "/none/teams.csv");
        assertTrue(missing.loadIncidents().isEmpty()); // first run: no file yet

        TestData.writeText(TestData.TEST_FOLDER + "/blocker.txt", "this is a file, not a folder");
        FileManager cannotWrite = new FileManager(TestData.TEST_FOLDER + "/blocker.txt/incidents.csv",
                TestData.TEST_FOLDER + "/blocker.txt/teams.csv");
        try {
            cannotWrite.saveIncident(new RescueIncident(TestData.validDetails()));
            fail("A file that cannot be written should give an IOException");
        } catch (IOException e) {
            // expected
        }
        new File(TestData.TEST_FOLDER + "/folderAsFile/incidents.csv").mkdirs(); // a folder where a file should be
        FileManager cannotRead = new FileManager(TestData.TEST_FOLDER + "/folderAsFile/incidents.csv",
                TestData.TEST_FOLDER + "/x/teams.csv");
        try {
            cannotRead.loadIncidents();
            fail("A file that cannot be read should give an IOException");
        } catch (IOException e) {
            // expected
        }

        RescueIncident completed = saveAnIncident();
        completed.assignTeam(TestData.makeTeam("T001", TestData.list("mammal"), TestData.list("trapped rescue"), 2,
                "net", "animal carrier"));
        completed.updateStatus(IncidentStatus.COMPLETED);
        files.saveAssignment(completed);
        files.saveStatus(completed);
        RescueIncident open = new RescueIncident(TestData.validDetails());
        open.recordPriority(88, PriorityLevel.CRITICAL);
        List<RescueIncident> both = new ArrayList<RescueIncident>();
        both.add(files.loadIncidents().get(0)); // this one is COMPLETED
        both.add(open);
        String report = files.writeReport(both);
        assertTrue(new File(new File(TestData.TEST_FOLDER, "files"), "rescue_report.txt").exists());
        assertTrue(report.contains("Completed incidents: 1"));
        assertTrue(report.contains("Pending incidents: 1"));

        TestData.writeText(TestData.TEST_FOLDER + "/batch.csv", "animalType,condition,location,numberOfAnimals,"
                + "immediateDanger,specialRequirements,reporterContact\nbird,injured,Park,1,no,none,0771112233\n\n"
                + "mammal,trapped,Road,2,yes,net,0712223344\n");
        assertEquals(2, files.loadReportBatch(TestData.TEST_FOLDER + "/batch.csv").size());
    }
}

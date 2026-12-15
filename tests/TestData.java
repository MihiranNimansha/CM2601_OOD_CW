import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import exceptions.RescueException;
import model.AnimalType;
import model.Equipment;
import model.RescueIncident;
import model.RescueTeam;
import model.Skill;
import model.TeamMember;
import model.TeamRole;
import service.FileManager;
import service.IncidentManager;
import util.AppLogger;

// Small helper methods used by the test classes (not a test class itself)
public class TestData {

    // The tests write their files here and the folder is deleted afterwards
    public static final String TEST_FOLDER = "test-data";

    // Called from @Before: start with an empty test folder and write the log lines there
    public static void prepare() {
        deleteFolder(new File(TEST_FOLDER));
        AppLogger.setLogFile(TEST_FOLDER + "/test.log");
    }

    // Called from @After: remove everything the test created
    public static void cleanUp() {
        deleteFolder(new File(TEST_FOLDER));
    }

    // A report with these details must be rejected with the given kind of exception
    public static void assertReportRejected(String[] reportDetails, Class<? extends RescueException> expected) {
        try {
            new RescueIncident(reportDetails);
            fail("The report should be rejected with " + expected.getSimpleName());
        } catch (RescueException e) {
            assertTrue("Wrong exception: " + e, expected.isInstance(e));
        }
    }

    public static String[] details(String type, String condition, String location, String number,
                                   String danger, String needs, String contact) {
        return new String[]{type, condition, location, number, danger, needs, contact};
    }

    public static String[] validDetails() {
        return details("bird", "injured", "Galle Road Colombo 03", "2", "yes", "animal carrier", "0771112233");
    }

    public static List<String> list(String... items) {
        return new ArrayList<String>(Arrays.asList(items));
    }

    public static List<AnimalType> enumAnimals(String... words) {
        return AnimalType.fromTexts(Arrays.asList(words));
    }

    public static List<Skill> enumSkills(String... words) {
        return Skill.fromTexts(Arrays.asList(words));
    }

    // Make a team (with one member) that has the given equipment types
    public static RescueTeam makeTeam(String id, List<String> animals, List<String> skills, int max,
                                      String... equipmentTypes) {
        RescueTeam team = new RescueTeam(id, AnimalType.fromTexts(animals), Skill.fromTexts(skills), max);
        int number = 1;
        for (String type : equipmentTypes) {
            team.addEquipment(new Equipment("E" + number, type, type));
            number++;
        }
        team.addMember(new TeamMember("Test Member", "0771234567", "M1", TeamRole.TEAM_LEADER));
        return team;
    }

    public static FileManager newFileManager(String name) {
        File folder = new File(TEST_FOLDER, name);
        folder.mkdirs();
        return new FileManager(new File(folder, "incidents.csv").getPath(),
                new File(folder, "teams.csv").getPath());
    }

    public static IncidentManager newManager(String name) {
        RescueIncident.setNextId(1);
        return new IncidentManager(newFileManager(name));
    }

    public static void writeText(String path, String text) throws IOException {
        File file = new File(path);
        file.getParentFile().mkdirs();
        FileWriter writer = new FileWriter(file);
        try {
            writer.write(text);
        } finally {
            writer.close();
        }
    }

    public static void deleteFolder(File folder) {
        File[] files = folder.listFiles();
        if (files != null) {
            for (File file : files) {
                deleteFolder(file);
            }
        }
        folder.delete();
    }

    public static String repeat(String text, int times) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < times; i++) {
            result.append(text);
        }
        return result.toString();
    }
}

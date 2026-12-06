package model;

import java.util.ArrayList;
import java.util.List;

import exceptions.InvalidTeamException;

// The rescue skills a team can have and an incident can need
public enum Skill {
    FIRST_AID, TRAPPED_RESCUE, RELOCATION, ANIMAL_CARE;

    // The text used on the screen and in the CSV files, for example "first aid"
    @Override
    public String toString() {
        return name().toLowerCase().replace('_', ' ');
    }

    // Turn typed or loaded text into a Skill
    public static Skill fromText(String text) {
        if (text != null) {
            for (Skill skill : values()) {
                if (skill.toString().equals(text.trim().toLowerCase())) {
                    return skill;
                }
            }
        }
        throw new InvalidTeamException("Invalid skill: " + text
                + " (use first aid, trapped rescue, relocation or animal care)");
    }

    // Turn a list of texts into a list of Skill
    public static List<Skill> fromTexts(List<String> texts) {
        List<Skill> skills = new ArrayList<Skill>();
        for (String text : texts) {
            skills.add(fromText(text));
        }
        return skills;
    }
}

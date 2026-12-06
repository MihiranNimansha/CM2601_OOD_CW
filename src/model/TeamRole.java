package model;

import exceptions.InvalidInputException;

// The role of a member inside a rescue team.
public enum TeamRole {
    TEAM_LEADER("Team Leader"), RESCUER("Rescuer");

    private final String label;

    TeamRole(String label) {
        this.label = label;
    }

    // The text used on the screen and in the CSV files
    @Override
    public String toString() {
        return label;
    }

    // Turn loaded text into a TeamRole
    public static TeamRole fromText(String text) {
        if (text != null) {
            for (TeamRole role : values()) {
                if (role.label.equalsIgnoreCase(text.trim())) {
                    return role;
                }
            }
        }
        throw new InvalidInputException("Team member role must be Team Leader or Rescuer: " + text);
    }
}

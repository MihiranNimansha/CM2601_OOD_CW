package model;

// A piece of equipment that a rescue team owns
public class Equipment {

    private String equipmentId;
    private String name;
    private String type;

    public Equipment(String equipmentId, String name, String type) {
        this.equipmentId = equipmentId;
        this.name = name;
        this.type = type;
    }

    public String getEquipmentId() {
        return equipmentId;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    // True if this equipment is the type that is required
    public boolean matches(String requiredType) {
        return requiredType != null && type.equalsIgnoreCase(requiredType.trim());
    }
}

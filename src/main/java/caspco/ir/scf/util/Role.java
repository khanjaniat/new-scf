package caspco.ir.scf.util;

public enum Role {
    USER("USER"),
    BRANCH("BRANCH"),
    BRANCHM("BRANCHM"),
    BRANCHH("BRANCHH"),
    ADMIN("ADMIN"),
    SYSTEM("SYSTEM");

    private final String value;


    Role(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static Role fromValue(String value) {
        for (Role role : Role.values()) {
            if (role.value.equals(value)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown role value: " + value);
    }


    public static Role fromValueSafe(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        for (Role role : Role.values()) {
            if (role.value.equalsIgnoreCase(value.trim())) {
                return role;
            }
        }
        return null;
    }

    /**
     * Maps roleId (BigDecimal) to Role enum
     * Adjust the mapping based on your actual roleId values in the database
     * Example: 1 = ADMIN, 2 = BRANCH, 3 = USER
     */
    public static Role fromRoleId(java.math.BigDecimal roleId) {
        if (roleId == null) {
            return null;
        }
        int id = roleId.intValue();
        return switch (id) {
            case 1 -> ADMIN;
            case 2 -> BRANCH;
            case 110 -> BRANCH;
            case 3 -> USER;
            case 0 -> SYSTEM;

            default -> throw new IllegalArgumentException("Unknown roleId: " + id);
        };
    }

    /**
     * Gets the int roleId for this Role enum (reverse of fromRoleId)
     * ADMIN = 1, BRANCH = 2, USER = 3
     */
    public int getRoleId() {
        return switch (this) {
            case ADMIN -> 1;
            case BRANCH -> 2;
            case USER -> 3;
            case BRANCHM -> 4;
            case BRANCHH -> 5;
            case SYSTEM -> 0;
        };
    }


    public static int getAdminRoleId() {
        return ADMIN.getRoleId();
    }


    public static int getRoleId(Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Role cannot be null");
        }
        return switch (role) {
            case ADMIN -> 1;
            case BRANCH -> 2;
            case USER -> 3;
            case BRANCHM -> 4;
            case BRANCHH -> 5;
            case SYSTEM -> 0;
        };
    }


    public static Integer getRoleIdFromString(String roleString) {
        Role role = fromValueSafe(roleString);
        return role != null ? role.getRoleId() : null;
    }

    public static Role fromKeycloakRoleName(String roleName) {
        if (roleName == null) return null;
        return switch (roleName.toUpperCase()) {

            case "SCF_LEVEL_ONE" -> BRANCH;
            case "SCF_LEVEL_TWO" -> BRANCHM;
            case "SCF_LEVEL_THREE" -> BRANCHH;
            case "SCF_ADMIN" -> ADMIN;
            default -> null;
//            default -> ADMIN;
        };
    }
}


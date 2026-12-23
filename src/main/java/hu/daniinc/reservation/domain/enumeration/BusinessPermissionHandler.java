package hu.daniinc.reservation.domain.enumeration;

import java.util.EnumSet;
import java.util.Set;

public enum BusinessPermissionHandler {
    OWNER(
        EnumSet.allOf(BusinessPermission.class)
    );

    private final Set<BusinessPermission> permissions;

    BusinessPermissionHandler(Set<BusinessPermission> permissions) {
        this.permissions = permissions;
    }

    public Set<BusinessPermission> getPermissions() {
        return EnumSet.copyOf(permissions);
    }
}

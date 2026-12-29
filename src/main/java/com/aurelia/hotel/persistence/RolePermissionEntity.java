package com.aurelia.hotel.persistence;

import jakarta.persistence.*;

@Entity
@Table(
        name = "hotel_role_permissions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_role_permission",
                        columnNames = {"role_name", "permission_key"}
                )
        }
)
public class RolePermissionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "role_name", nullable = false)
    private String roleName;

    @Column(name = "permission_key", nullable = false)
    private String permissionKey;

    private int position;

    protected RolePermissionEntity() {
    }

    public RolePermissionEntity(
            String roleName,
            String permissionKey,
            int position) {

        this.roleName = roleName;
        this.permissionKey = permissionKey;
        this.position = position;
    }

    public Long getId() { return id; }
    public String getRoleName() { return roleName; }
    public String getPermissionKey() { return permissionKey; }
    public int getPosition() { return position; }
}
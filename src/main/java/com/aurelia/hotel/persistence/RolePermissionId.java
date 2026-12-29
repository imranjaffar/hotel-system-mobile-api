package com.aurelia.hotel.persistence;
import java.io.Serializable;
import java.util.Objects;
public class RolePermissionId implements Serializable {
    private String roleName; private String permissionKey;
    public RolePermissionId(){}
    public RolePermissionId(String roleName,String permissionKey){this.roleName=roleName;this.permissionKey=permissionKey;}
    @Override public boolean equals(Object other){return other instanceof RolePermissionId id&&Objects.equals(roleName,id.roleName)&&Objects.equals(permissionKey,id.permissionKey);}
    @Override public int hashCode(){return Objects.hash(roleName,permissionKey);}
}

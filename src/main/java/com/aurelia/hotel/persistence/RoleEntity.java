package com.aurelia.hotel.persistence;

import jakarta.persistence.*;

@Entity
@Table(
        name = "hotel_roles",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_hotel_role_name",
                        columnNames = "name"
                )
        }
)
public class RoleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    protected RoleEntity() {
    }

    public RoleEntity(String name) {
        this.name = name;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
}
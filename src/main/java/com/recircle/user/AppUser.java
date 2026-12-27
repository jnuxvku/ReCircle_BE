package com.recircle.user;

import com.recircle.common.ApiException;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

@Entity
public class AppUser {
    public static final String DEMO_RESIDENT = "resident-demo";
    public static final String DEMO_COLLECTOR = "collector-demo";

    @Id
    private String id;
    private String name;
    @Enumerated(EnumType.STRING)
    private Role role;

    protected AppUser() {}

    public AppUser(String id, String name, Role role) {
        this.id = id;
        this.name = name;
        this.role = role;
    }

    public void requireRole(Role needed) {
        if (role != needed) {
            throw ApiException.forbidden("WRONG_ROLE", "Only a " + needed.name().toLowerCase() + " can do this.");
        }
    }

    public boolean is(AppUser other) {
        return other != null && id.equals(other.id);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public Role getRole() { return role; }
}

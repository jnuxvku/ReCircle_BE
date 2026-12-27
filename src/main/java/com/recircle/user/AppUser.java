package com.recircle.user;

import com.recircle.common.ApiException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * An anonymous account: a nickname and a role, nothing about the person. Each device has one per role,
 * and both share the device's key.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "app_user_key_role", columnNames = {"key_hash", "role"}))
public class AppUser {
    public static final int MAX_NAME = 24;

    @Id
    private String id;
    private String name;
    @Enumerated(EnumType.STRING)
    private Role role;
    /** Null on the givers of sample posts: nobody can sign in as them. */
    @Column(name = "key_hash", length = 64)
    private String keyHash;

    protected AppUser() {}

    public AppUser(String id, String name, Role role, String keyHash) {
        this.id = id;
        this.name = name;
        this.role = role;
        this.keyHash = keyHash;
    }

    public void requireRole(Role needed) {
        if (role != needed) {
            throw ApiException.forbidden("WRONG_ROLE", "Only a " + needed.name().toLowerCase() + " can do this.");
        }
    }

    public boolean is(AppUser other) {
        return other != null && id.equals(other.id);
    }

    void rename(String name) {
        this.name = name;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public Role getRole() { return role; }
    public String getKeyHash() { return keyHash; }
}

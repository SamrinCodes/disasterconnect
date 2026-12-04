package com.novatech.dc;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
public class AppUser {
    @Id @GeneratedValue public Long id;
    @Column(unique = true) public String username;
    public String name, role;   // role: ADMIN, VOLUNTEER or NGO
    @JsonIgnore public String passwordHash;

    public AppUser() {}
    public AppUser(String username, String name, String role, String passwordHash) {
        this.username = username; this.name = name; this.role = role; this.passwordHash = passwordHash;
    }
}

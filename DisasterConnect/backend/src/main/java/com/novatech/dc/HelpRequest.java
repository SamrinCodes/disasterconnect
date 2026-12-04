package com.novatech.dc;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class HelpRequest {
    @Id @GeneratedValue public Long id;
    @Column(unique = true, nullable = false) public String clientId;   // made on the device, stops duplicate sync
    public String name, phone, type, location, assignedTo, source;
    @Column(length = 1000) public String details;
    public String priority = "MEDIUM";   // LOW, MEDIUM, HIGH, CRITICAL
    public String status = "PENDING";    // PENDING, VERIFIED, ASSIGNED, RESOLVED
    public Instant createdAt = Instant.now();
}

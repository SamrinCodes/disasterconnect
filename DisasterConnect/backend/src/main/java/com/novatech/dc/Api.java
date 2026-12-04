package com.novatech.dc;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class Api {
    private final Requests reqs; private final Users users; private final BCryptPasswordEncoder enc;
    private final Map<String, AppUser> tokens = new ConcurrentHashMap<>();   // login tokens (cleared on restart)

    Api(Requests reqs, Users users, BCryptPasswordEncoder enc) { this.reqs = reqs; this.users = users; this.enc = enc; }

    private AppUser who(String h) { return h == null ? null : tokens.get(h.replace("Bearer ", "")); }

    private AppUser need(String h, String... roles) {
        AppUser u = who(h);
        if (u == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (!List.of(roles).contains(u.role)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return u;
    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody Map<String, String> b) {
        AppUser u = users.findByUsername(b.get("username")).orElse(null);
        if (u == null || !enc.matches(String.valueOf(b.get("password")), u.passwordHash))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong username or password");
        String t = UUID.randomUUID().toString();
        tokens.put(t, u);
        return Map.of("token", t, "role", u.role, "name", u.name, "username", u.username);
    }

    // Open to everyone (citizens). A logged-in volunteer is recorded as source VOLUNTEER.
    @PostMapping("/requests")
    public HelpRequest submit(@RequestBody HelpRequest in, @RequestHeader(value = "Authorization", required = false) String h) {
        if (in.clientId == null || in.type == null || in.name == null || in.phone == null || in.location == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing fields");
        Optional<HelpRequest> old = reqs.findByClientId(in.clientId);
        if (old.isPresent()) return old.get();   // already synced earlier
        HelpRequest r = new HelpRequest();
        r.clientId = in.clientId; r.name = in.name; r.phone = in.phone; r.type = in.type;
        r.location = in.location; r.details = in.details;
        AppUser u = who(h);
        r.source = u != null && u.role.equals("VOLUNTEER") ? "VOLUNTEER" : "CITIZEN";
        return reqs.save(r);
    }

    @GetMapping("/requests")
    public List<HelpRequest> list(@RequestHeader(value = "Authorization", required = false) String h) {
        AppUser u = need(h, "ADMIN", "NGO");
        return u.role.equals("ADMIN") ? reqs.findAll(Sort.by(Sort.Direction.DESC, "id")) : reqs.findByAssignedToOrderByIdDesc(u.username);
    }

    @PutMapping("/requests/{id}")
    public HelpRequest update(@PathVariable Long id, @RequestBody HelpRequest in, @RequestHeader(value = "Authorization", required = false) String h) {
        AppUser u = need(h, "ADMIN", "NGO");
        HelpRequest r = reqs.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (u.role.equals("ADMIN")) {
            if (in.priority != null) r.priority = in.priority;
            if (in.assignedTo != null && !in.assignedTo.isBlank()) r.assignedTo = in.assignedTo;
            if (in.status != null) r.status = in.status;
        } else {   // NGO: only its own requests, and only to mark them resolved
            if (!u.username.equals(r.assignedTo) || !"RESOLVED".equals(in.status)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            r.status = "RESOLVED";
        }
        return reqs.save(r);
    }

    @GetMapping("/assignees")
    public List<AppUser> assignees(@RequestHeader(value = "Authorization", required = false) String h) {
        need(h, "ADMIN");
        return users.findByRoleNot("ADMIN");
    }

    @DeleteMapping("/requests/{id}")
    public Map<String, Integer> delete(@PathVariable Long id, @RequestHeader(value = "Authorization", required = false) String h) {
        need(h, "ADMIN");
        reqs.deleteById(id);
        return Map.of("deleted", 1);
    }

    @DeleteMapping("/requests/resolved")
    public Map<String, Integer> deleteResolved(@RequestHeader(value = "Authorization", required = false) String h) {
        need(h, "ADMIN");
        List<HelpRequest> done = reqs.findAll().stream().filter(r -> "RESOLVED".equals(r.status)).toList();
        reqs.deleteAll(done);
        return Map.of("deleted", done.size());
    }
}

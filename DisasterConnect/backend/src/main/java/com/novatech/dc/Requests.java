package com.novatech.dc;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface Requests extends JpaRepository<HelpRequest, Long> {
    Optional<HelpRequest> findByClientId(String clientId);
    List<HelpRequest> findByAssignedToOrderByIdDesc(String username);
}

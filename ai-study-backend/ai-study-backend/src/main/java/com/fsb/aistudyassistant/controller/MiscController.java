package com.fsb.aistudyassistant.controller;

import com.fsb.aistudyassistant.repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class MiscController {
    private final UserRepository userRepository;

    public MiscController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Public : ouvre http://IP_DU_PC:8080/api/health dans le navigateur du telephone pour tester la connexion. */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    /** Reserve au role ADMIN (gestion des roles). */
    @GetMapping("/admin/stats")
    public Map<String, Long> adminStats() {
        return Map.of("users", userRepository.count());
    }
}

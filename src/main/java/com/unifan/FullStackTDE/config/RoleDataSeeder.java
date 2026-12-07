package com.unifan.FullStackTDE.config;

import com.unifan.FullStackTDE.model.Role;
import com.unifan.FullStackTDE.repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(1)
public class RoleDataSeeder implements CommandLineRunner {

    private static final List<String> DEFAULT_ROLES = List.of(
            "ADMIN",
            "COORDENADOR",
            "PROFESSOR"
    );

    private final RoleRepository roleRepository;

    public RoleDataSeeder(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    public void run(String... args) {
        for (String roleName : DEFAULT_ROLES) {
            if (roleRepository.findByName(roleName).isEmpty()) {
                roleRepository.save(Role.builder().name(roleName).build());
            }
        }
    }
}

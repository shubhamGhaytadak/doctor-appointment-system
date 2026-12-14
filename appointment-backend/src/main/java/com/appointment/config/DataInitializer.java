package com.appointment.config;

import com.appointment.entity.Role;
import com.appointment.entity.User;
import com.appointment.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates a default admin on first start: admin@app.com / Admin@123 (change it!). */
@Component
public class DataInitializer implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public DataInitializer(UserRepository users, PasswordEncoder encoder) {
        this.users = users; this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (!users.existsByEmail("admin@app.com")) {
            User u = new User();
            u.setName("Admin");
            u.setEmail("admin@app.com");
            u.setPassword(encoder.encode("Train7River"));
            u.setRole(Role.ADMIN);
            users.save(u);
        }
    }
}

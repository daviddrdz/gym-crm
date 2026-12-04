package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class UsernameGenerator {
    private UserRepository userRepository;

    @Autowired
    public void setUserRepository(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String generate(String firstName, String lastName) {
        String base = firstName.strip() + "." + lastName.strip();
        String username = base;
        int serial = 1;
        while (userRepository.existsByUsername(username)) {
            username = base + serial++;
        }
        return username;
    }
}

package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserStatusService {
    private static final Logger log = LoggerFactory.getLogger(UserStatusService.class);

    public void changeStatus(User user, boolean active) {
        if (user.isActive() == active) {
            throw new ConflictException("User " + user.getUsername() + " is already " +
                    (active ? "active" : "inactive"));
        }
        user.setActive(active);
        log.info("User {} is now {}", user.getUsername(), active ? "active" : "inactive");
    }
}

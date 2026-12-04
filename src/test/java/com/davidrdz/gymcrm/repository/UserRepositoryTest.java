package com.davidrdz.gymcrm.repository;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.entity.User;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(AppConfig.class)
@Transactional
public class UserRepositoryTest {
    @Autowired private UserRepository repository;
    @Autowired private SessionFactory sessionFactory;

    @Test
    void shouldReturnTrueWhenUsernameExists() {
        User user = new User();
        user.setFirstName("Jane");
        user.setLastName("Doe");
        user.setUsername("Jane.Doe");
        user.setPassword("secret12345");
        user.setActive(true);
        sessionFactory.getCurrentSession().persist(user);
        assertTrue(repository.existsByUsername("Jane.Doe"));
    }

    @Test
    void shouldReturnFalseWhenUsernameDoesNotExist() {
        assertFalse(repository.existsByUsername("Nobody.Test"));
    }

    @Test
    void shouldFindUserByUsername() {
        User user = new User();
        user.setFirstName("Jane");
        user.setLastName("Doe");
        user.setUsername("Jane.Doe");
        user.setPassword("secret12345");
        user.setActive(true);
        sessionFactory.getCurrentSession().persist(user);
        sessionFactory.getCurrentSession().flush();
        sessionFactory.getCurrentSession().clear();

        User found = repository.findByUsername("Jane.Doe").orElseThrow();

        assertEquals("Jane", found.getFirstName());
    }

    @Test
    void shouldReturnEmptyWhenUserDoesNotExist() {
        assertTrue(repository.findByUsername("Nobody.Test").isEmpty());
    }
}

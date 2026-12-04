package com.davidrdz.gymcrm.repository;

import com.davidrdz.gymcrm.entity.Trainer;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class TrainerRepository {
    private final SessionFactory sessionFactory;

    public TrainerRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public Session session() {
        return sessionFactory.getCurrentSession();
    }

    public Trainer save(Trainer trainer) {
        session().persist(trainer);
        return trainer;
    }

    public Trainer update(Trainer trainer) {
        return session().merge(trainer);
    }

    public Optional<Trainer> findById(Long id) {
        return Optional.ofNullable(session().find(Trainer.class, id));
    }

    public Optional<Trainer> findByUsername(String username) {
        return session()
                .createQuery("from Trainer t where t.user.username = :username", Trainer.class)
                .setParameter("username", username)
                .uniqueResultOptional();
    }
}

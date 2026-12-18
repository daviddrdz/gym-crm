package com.davidrdz.gymcrm.repository;

import com.davidrdz.gymcrm.entity.Trainer;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class TrainerRepository {
    @PersistenceContext
    private EntityManager entityManager;

    private Session session() {
        return entityManager.unwrap(Session.class);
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

    public List<Trainer> findActiveNotAssignedToTrainee(String traineeUsername) {
        return session()
                .createQuery("""
                select tr from Trainer tr
                where tr.user.active = true
                  and tr.id not in (
                      select t.id from Trainee x join x.trainers t
                      where x.user.username = :username)
                order by tr.user.username
                """, Trainer.class)
                .setParameter("username", traineeUsername)
                .getResultList();
    }

    public List<Trainer> findByUsernames(Collection<String> usernames) {
        if (usernames.isEmpty()) {
            return List.of();
        }
        return session()
                .createQuery("from Trainer t where t.user.username in (:usernames)", Trainer.class)
                .setParameterList("usernames", usernames)
                .getResultList();
    }

    public boolean existsByFirstNameAndLastName(String firstName, String lastName) {
        Long count = session()
                .createQuery("""
                select count(t) from Trainer t
                where t.user.firstName = :firstName
                  and t.user.lastName = :lastName
                """, Long.class)
                .setParameter("firstName", firstName)
                .setParameter("lastName", lastName)
                .getSingleResult();
        return count > 0;
    }

    public Optional<Trainer> findByUsernameWithTrainees(String username) {
        return session()
                .createQuery("""
                select tr from Trainer tr
                join fetch tr.user u
                join fetch tr.specialization
                left join fetch tr.trainees t
                left join fetch t.user
                where u.username = :username
                """, Trainer.class)
                .setParameter("username", username)
                .uniqueResultOptional();
    }

    @Transactional(readOnly = true)
    public long countActive() {
        return session().createQuery(
                        "select count(t) from Trainer t where t.user.active = true", Long.class)
                .getSingleResult();
    }
}

package com.davidrdz.gymcrm.repository;

import com.davidrdz.gymcrm.entity.Trainee;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class TraineeRepository {
    private final SessionFactory sessionFactory;

    public TraineeRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    private Session session() {
        return sessionFactory.getCurrentSession();
    }

    public Trainee save(Trainee trainee) {
        session().persist(trainee);
        return trainee;
    }

    public Trainee update(Trainee trainee) {
        return session().merge(trainee);
    }

    public Optional<Trainee> findById(Long id) {
        return Optional.ofNullable(session().find(Trainee.class, id));
    }

    public Optional<Trainee> findByUsername(String username) {
        return session()
                .createQuery("from Trainee t where t.user.username = :username", Trainee.class)
                .setParameter("username", username)
                .uniqueResultOptional();
    }

    public void delete(Trainee trainee) {
        session().remove(trainee);
    }

    public boolean existsByFirstNameAndLastName(String firstName, String lastName) {
        Long count = session()
                .createQuery("""
                select count(t) from Trainee t
                where t.user.firstName = :firstName
                  and t.user.lastName = :lastName
                """, Long.class)
                .setParameter("firstName", firstName)
                .setParameter("lastName", lastName)
                .getSingleResult();
        return count > 0;
    }

    public Optional<Trainee> findByUsernameWithTrainers(String username) {
        return session()
                .createQuery("""
                select t from Trainee t
                join fetch t.user u
                left join fetch t.trainers tr
                left join fetch tr.user
                left join fetch tr.specialization
                where u.username = :username
                """, Trainee.class)
                .setParameter("username", username)
                .uniqueResultOptional();
    }
}
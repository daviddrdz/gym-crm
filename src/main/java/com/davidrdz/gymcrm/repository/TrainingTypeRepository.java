package com.davidrdz.gymcrm.repository;

import com.davidrdz.gymcrm.entity.TrainingType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TrainingTypeRepository {
    @PersistenceContext
    private EntityManager entityManager;

    private Session session() {
        return entityManager.unwrap(Session.class);
    }

    public Optional<TrainingType> findByName(String name) {
        return session()
                .createQuery("from TrainingType t where t.trainingTypeName = :name",
                        TrainingType.class)
                .setParameter("name", name)
                .uniqueResultOptional();
    }

    public List<TrainingType> findAll() {
        return session()
                .createQuery("from TrainingType t order by t.id", TrainingType.class)
                .getResultList();
    }

    public Optional<TrainingType> findById(Long id) {
        return Optional.ofNullable(session().find(TrainingType.class, id));
    }
}

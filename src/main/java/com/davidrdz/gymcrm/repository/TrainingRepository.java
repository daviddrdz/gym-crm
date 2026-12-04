package com.davidrdz.gymcrm.repository;

import com.davidrdz.gymcrm.entity.Training;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class TrainingRepository {
    private final SessionFactory sessionFactory;

    public TrainingRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    private Session session() {
        return sessionFactory.getCurrentSession();
    }

    public Training save(Training training) {
        session().persist(training);
        return training;
    }

    public List<Training> findByTrainee(String traineeUsername, LocalDate from, LocalDate to,
                                        String trainerName, String trainingTypeName) {
        StringBuilder hql = new StringBuilder(
                "select t from Training t where t.trainee.user.username = :username");
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("username", traineeUsername);

        if (from != null) {
            hql.append(" and t.trainingDate >= :from");
            params.put("from", from);
        }
        if (to != null) {
            hql.append(" and t.trainingDate <= :to");
            params.put("to", to);
        }
        if (trainerName != null) {
            hql.append(" and t.trainer.user.firstName = :trainerName");
            params.put("trainerName", trainerName);
        }
        if (trainingTypeName != null) {
            hql.append(" and t.trainingType.trainingTypeName = :trainingTypeName");
            params.put("trainingTypeName", trainingTypeName);
        }
        hql.append(" order by t.trainingDate");

        Query<Training> query = session().createQuery(hql.toString(), Training.class);
        params.forEach(query::setParameter);
        return query.getResultList();
    }

    public List<Training> findByTrainer(String trainerUsername, LocalDate from, LocalDate to, String traineeName) {
        StringBuilder hql = new StringBuilder(
                "select t from Training t where t.trainer.user.username = :username");
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("username", trainerUsername);

        if (from != null) {
            hql.append(" and t.trainingDate >= :from");
            params.put("from", from);
        }
        if (to != null) {
            hql.append(" and t.trainingDate <= :to");
            params.put("to", to);
        }
        if (traineeName != null) {
            hql.append(" and t.trainee.user.firstName = :traineeName");
            params.put("traineeName", traineeName);
        }
        hql.append(" order by t.trainingDate");

        Query<Training> query = session().createQuery(hql.toString(), Training.class);
        params.forEach(query::setParameter);
        return query.getResultList();
    }
}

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

    private static final String FETCH_TRAINING = """
            select t from Training t
            join fetch t.trainee te join fetch te.user teu
            join fetch t.trainer tr join fetch tr.user tru
            join fetch t.trainingType tt
            """;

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
        StringBuilder hql = new StringBuilder(FETCH_TRAINING).append(" where teu.username = :username");
        Map<String, Object> params = new HashMap<>();
        params.put("username", traineeUsername);

        addDateFilters(hql, params, from, to);
        if (trainerName != null) {
            hql.append(" and tru.firstName = :trainerName");
            params.put("trainerName", trainerName);
        }
        if (trainingTypeName != null) {
            hql.append(" and tt.trainingTypeName = :typeName");
            params.put("typeName", trainingTypeName);
        }
        return run(hql, params);
    }

    public List<Training> findByTrainer(String trainerUsername, LocalDate from, LocalDate to,
                                        String traineeName) {
        StringBuilder hql = new StringBuilder(FETCH_TRAINING).append(" where tru.username = :username");
        Map<String, Object> params = new HashMap<>();
        params.put("username", trainerUsername);

        addDateFilters(hql, params, from, to);
        if (traineeName != null) {
            hql.append(" and teu.firstName = :traineeName");
            params.put("traineeName", traineeName);
        }
        return run(hql, params);
    }

    private void addDateFilters(StringBuilder hql, Map<String, Object> params,
                                LocalDate from, LocalDate to) {
        if (from != null) {
            hql.append(" and t.trainingDate >= :from");
            params.put("from", from);
        }
        if (to != null) {
            hql.append(" and t.trainingDate <= :to");
            params.put("to", to);
        }
    }

    private List<Training> run(StringBuilder hql, Map<String, Object> params) {
        hql.append(" order by t.trainingDate");
        Query<Training> query = session().createQuery(hql.toString(), Training.class);
        params.forEach(query::setParameter);
        return query.getResultList();
    }
}

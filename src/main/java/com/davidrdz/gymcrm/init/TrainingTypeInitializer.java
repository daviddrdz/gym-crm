package com.davidrdz.gymcrm.init;

import com.davidrdz.gymcrm.entity.TrainingType;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class TrainingTypeInitializer implements SmartInitializingSingleton {
    private static final Logger log = LoggerFactory.getLogger(TrainingTypeInitializer.class);

    private final SessionFactory sessionFactory;
    private final TransactionTemplate tx;
    private final String[] typeNames;

    public TrainingTypeInitializer(SessionFactory sessionFactory,
                                   PlatformTransactionManager txManager,
                                   @Value("${training.types}") String[] typeNames) {
        this.sessionFactory = sessionFactory;
        this.tx = new TransactionTemplate(txManager);
        this.typeNames = typeNames;
    }

    @Override
    public void afterSingletonsInstantiated() {
        tx.executeWithoutResult(status -> {
            Session session = sessionFactory.getCurrentSession();
            for (String name : typeNames) {
                Long count = session.createQuery(
                        "SELECT count(t) FROM TrainingType t WHERE t.trainingTypeName = :name",
                        Long.class)
                        .setParameter("name", name)
                        .getSingleResult();
                if (count == 0) {
                    TrainingType type = new TrainingType();
                    type.setTrainingTypeName(name);
                    session.persist(type);
                    log.info("Training type {} created", name);
                }
            }
        });
    }
}

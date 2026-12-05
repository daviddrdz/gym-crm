package com.davidrdz.gymcrm;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.web.WebConfig;
import com.davidrdz.gymcrm.web.filter.RequestLoggingFilter;
import com.davidrdz.gymcrm.web.filter.TransactionIdFilter;
import jakarta.servlet.Filter;
import org.apache.catalina.Context;
import org.apache.catalina.Wrapper;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.descriptor.web.FilterDef;
import org.apache.tomcat.util.descriptor.web.FilterMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;

import java.nio.file.Files;

public class GymCrmApplication {
    private static final Logger log = LoggerFactory.getLogger(GymCrmApplication.class);
    private static final String DEFAULT_PORT = "8080";

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("SERVER_PORT", DEFAULT_PORT));

        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(Files.createTempDirectory("gym-crm-tomcat").toString());
        tomcat.setPort(port);
        tomcat.getConnector();

        Context context = tomcat.addContext("", null);
        registerFilter(context, "transactionIdFilter", new TransactionIdFilter());
        registerFilter(context, "requestLoggingFilter", new RequestLoggingFilter());

        AnnotationConfigWebApplicationContext springContext = new AnnotationConfigWebApplicationContext();
        springContext.register(AppConfig.class, WebConfig.class);

        Wrapper dispatcher = Tomcat.addServlet(context, "dispatcher", new DispatcherServlet(springContext));
        dispatcher.setLoadOnStartup(1);
        context.addServletMapping("/", "dispatcher");

        tomcat.start();
        log.info("Gym CRM API listening on http://localhost:{}", port);
        tomcat.getServer().await();
    }

    private static void registerFilter(Context context, String name, Filter filter) {
        FilterDef definition = new FilterDef();
        definition.setFilterName(name);
        definition.setFilter(filter);
        context.addFilterDef(definition);

        FilterMap mapping = new FilterMap();
        mapping.setFilterName(name);
        mapping.addURLPattern("/*");
        context.addFilterMap(mapping);
    }
}
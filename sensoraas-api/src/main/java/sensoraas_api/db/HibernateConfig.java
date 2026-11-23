// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

// package sensoraas_api.db;

// import fence.util.ConfigurationData;
// import lombok.extern.slf4j.Slf4j;
// import org.hibernate.Session;
// import org.hibernate.SessionFactory;
// import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
// import org.hibernate.cfg.Configuration;
// import org.hibernate.service.ServiceRegistry;
// //import sensoraas_apiEO

// import java.util.Properties;

// @Slf4j
// public class HibernateConfig {

//     private static SessionFactory sessionJavaConfigFactory;
//     private static ThreadLocal<Session> threadLocal;

//     private static SessionFactory buildSessionJavaConfigFactory(ConfigurationData configurationData) {
//         try {

//             Configuration configuration = new Configuration();

//             //Create Properties, can be read from property files too
//             Properties props = new Properties();
//             props.put("hibernate.hikari.dataSourceClassName", configurationData.getItem("database", "dataSourceClassName"));
//             props.put("hibernate.hikari.dataSource.url", "jdbc:" + configurationData.getItem("database", "jdbc") + "://" + configurationData.getItem("database", "host") + ":" + configurationData.getItem("database", "port") + "/" + configurationData.getItem("database", "database"));
//             props.put("hibernate.hikari.dataSource.user", configurationData.getItem("database", "user"));
//             props.put("hibernate.hikari.dataSource.password", configurationData.getItem("database", "password"));
//             props.put("hibernate.connection.provider_class", "org.hibernate.hikaricp.internal.HikariCPConnectionProvider");
//             props.put("hibernate.hbm2ddl.auto", "none");

//             configuration.addResource("device_info.xml");

//             configuration.setProperties(props);
// //            configuration.addAnnotatedClass(EP5GNetworkConfiguration.class);

//             ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder().applySettings(configuration.getProperties()).build();
//             log.info("Hibernate Java Config serviceRegistry created");

//             threadLocal = new ThreadLocal<>();

//             return configuration.buildSessionFactory(serviceRegistry);
//         } catch (Throwable ex) {
//             log.error("Initial SessionFactory creation failed.", ex);
//             throw new ExceptionInInitializerError(ex);
//         }
//     }

//     public static Session getSession() {
//         Session session = threadLocal.get();
//         if (session == null) {
//             session = sessionJavaConfigFactory.openSession();
//             threadLocal.set(session);
//         }
//         return session;
//     }

//     public static void closeSession() {
//         Session session = threadLocal.get();
//         if (session != null) {
//             session.close();
//             threadLocal.set(null);
//         }
//     }

//     public static SessionFactory getSessionJavaConfigFactory(ConfigurationData configurationData) {
//         if (sessionJavaConfigFactory == null)
//             sessionJavaConfigFactory = buildSessionJavaConfigFactory(configurationData);
//         return sessionJavaConfigFactory;
//     }
// }

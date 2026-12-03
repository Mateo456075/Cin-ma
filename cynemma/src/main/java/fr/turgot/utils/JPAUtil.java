package fr.turgot.utils;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.HashMap;
import java.util.Map;

public final class JPAUtil {
    private JPAUtil() {
    }

    public static EntityManagerFactory getEntityManagerFactory() {
        return EntityManagerFactoryHolder.INSTANCE;
    }

    public static void shutdown() {
        synchronized (JPAUtil.class) {
            EntityManagerFactory factory = EntityManagerFactoryHolder.INSTANCE;
            if (factory.isOpen()) {
                factory.close();
            }
        }
    }

    private static class EntityManagerFactoryHolder {
        private static final EntityManagerFactory INSTANCE = createEntityManagerFactory();

        private static EntityManagerFactory createEntityManagerFactory() {
            Map<String, Object> properties = new HashMap<>();
            properties.put("jakarta.persistence.jdbc.url", setting("cynemma.db.url", "CYNEMMA_DB_URL"));
            properties.put("jakarta.persistence.jdbc.user", setting("cynemma.db.user", "CYNEMMA_DB_USER"));
            properties.put("jakarta.persistence.jdbc.password", setting("cynemma.db.password", "CYNEMMA_DB_PASSWORD"));
            return Persistence.createEntityManagerFactory("cynemma", properties);
        }

        private static String setting(String systemProperty, String environmentVariable) {
            String value = System.getProperty(systemProperty);
            if (value == null || value.isBlank()) {
                value = System.getenv(environmentVariable);
            }
            if (value == null || value.isBlank()) {
                throw new IllegalStateException("Configure -D" + systemProperty + " or " + environmentVariable);
            }
            return value;
        }
    }
}

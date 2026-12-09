package es.tracker.config;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

import java.util.Map;

/**
 * Proveedor del {@link SessionFactory} de Hibernate para toda la aplicacion
 * (el SessionFactoryProvider del proyecto de clase).
 *
 * <p>El SessionFactory es costoso de crear y esta pensado para vivir mientras
 * dure la aplicacion, asi que se crea una sola vez al arrancar a partir de
 * hibernate.cfg.xml. La url, el usuario y la contraseña no estan en el xml: se
 * ponen desde {@link ConfiguracionBD} para no dejarlos escritos en el codigo.</p>
 */
public final class FabricaSesiones {

    private static SessionFactory sessionFactory;

    private FabricaSesiones() {
    }

    /**
     * Crea el SessionFactory compartido. Se llama una vez al arrancar la aplicacion.
     *
     * @param configuracion url, usuario y contraseña de la base de datos
     */
    public static void iniciar(ConfiguracionBD configuracion) {
        sessionFactory = crear(configuracion, Map.of());
    }

    /**
     * Devuelve el SessionFactory compartido.
     *
     * @return el SessionFactory configurado con hibernate.cfg.xml
     * @throws IllegalStateException si todavia no se ha llamado a {@link #iniciar(ConfiguracionBD)}
     */
    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            throw new IllegalStateException("Hibernate no está iniciado.");
        }
        return sessionFactory;
    }

    /**
     * Cierra el SessionFactory compartido y con el las conexiones. Se llama al salir.
     */
    public static void cerrar() {
        if (sessionFactory != null) {
            sessionFactory.close();
        }
    }

    /**
     * Crea un SessionFactory nuevo con hibernate.cfg.xml, la configuracion de la base
     * de datos y algunos ajustes mas. Los tests lo usan para trabajar con H2.
     *
     * @param configuracion url, usuario y contraseña
     * @param ajustes       propiedades de Hibernate que sustituyen a las del xml
     * @return el SessionFactory nuevo
     */
    public static SessionFactory crear(ConfiguracionBD configuracion, Map<String, String> ajustes) {
        Configuration cfg = new Configuration().configure();
        cfg.setProperty("hibernate.connection.url", configuracion.url());
        cfg.setProperty("hibernate.connection.username", configuracion.usuario());
        cfg.setProperty("hibernate.connection.password", configuracion.password());
        ajustes.forEach(cfg::setProperty);
        return cfg.buildSessionFactory();
    }
}

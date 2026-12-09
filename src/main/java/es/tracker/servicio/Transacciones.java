package es.tracker.servicio;

import es.tracker.repositorio.PersistenciaException;
import jakarta.persistence.PersistenceException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.util.function.Supplier;

/**
 * Abre y cierra las transacciones de los servicios, igual que en el EquipoService
 * de clase: coge la sesion con getCurrentSession(), abre una {@link Transaction},
 * hace el trabajo con los repositorios y hace commit, o rollback si algo falla.
 * Con current_session_context_class=thread hasta las lecturas necesitan transaccion.
 */
final class Transacciones {

    private Transacciones() {
    }

    /**
     * Ejecuta un trabajo dentro de una transaccion y devuelve su resultado.
     *
     * @param sessionFactory fabrica de sesiones compartida
     * @param trabajo        lo que hay que hacer con los repositorios
     * @param mensajeError   mensaje para el usuario si falla la base de datos
     * @param <T>            tipo del resultado
     * @return lo que devuelve el trabajo
     * @throws PersistenciaException si falla la base de datos; no se guarda nada
     */
    static <T> T ejecutar(SessionFactory sessionFactory, Supplier<T> trabajo, String mensajeError) {
        Session session = sessionFactory.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            T resultado = trabajo.get();
            tx.commit();
            return resultado;
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            if (ex instanceof PersistenceException) {
                throw new PersistenciaException(mensajeError, ex);
            }
            throw ex;
        }
    }

    /**
     * Ejecuta un trabajo sin resultado dentro de una transaccion.
     *
     * @param sessionFactory fabrica de sesiones compartida
     * @param trabajo        lo que hay que hacer con los repositorios
     * @param mensajeError   mensaje para el usuario si falla la base de datos
     * @throws PersistenciaException si falla la base de datos; no se guarda nada
     */
    static void ejecutarSinResultado(SessionFactory sessionFactory, Runnable trabajo, String mensajeError) {
        ejecutar(sessionFactory, () -> {
            trabajo.run();
            return null;
        }, mensajeError);
    }
}

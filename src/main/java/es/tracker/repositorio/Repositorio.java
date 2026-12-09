package es.tracker.repositorio;

import java.util.List;
import java.util.Optional;

/**
 * Contrato generico de acceso a datos (patron Repository), como el Repository
 * del proyecto de clase. No sabe nada de transacciones: solo define el CRUD.
 * La implementacion decide como hacerlo y el servicio abre y cierra la transaccion.
 *
 * @param <T>  tipo de entidad
 * @param <ID> tipo del identificador de la entidad
 */
public interface Repositorio<T, ID> {

    /**
     * Busca una entidad por su identificador.
     *
     * @param id identificador
     * @return la entidad si existe, o vacio si no
     */
    Optional<T> buscarPorId(ID id);

    /**
     * Recupera todas las entidades.
     *
     * @return lista, posiblemente vacia, con todas las entidades
     */
    List<T> listar();

    /**
     * Guarda una entidad: la crea si es nueva o la actualiza si ya existe.
     *
     * @param entidad entidad a guardar
     * @return la entidad guardada (puede ser otra instancia)
     */
    T guardar(T entidad);

    /**
     * Borra una entidad.
     *
     * @param entidad entidad a borrar
     */
    void borrar(T entidad);
}

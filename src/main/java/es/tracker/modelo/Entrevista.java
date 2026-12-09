package es.tracker.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Entrevista de una candidatura. Pertenece a una {@link Oferta}.
 * Los getters y setters los genera Lombok.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "entrevista")
public class Entrevista {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_oferta", nullable = false)
    private Oferta oferta;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Convert(converter = ConversorTipoEntrevista.class)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoEntrevista tipo;

    @Column(name = "notas", columnDefinition = "TEXT")
    private String notas;

    @Convert(converter = ConversorResultado.class)
    @Column(name = "resultado", nullable = false, length = 20)
    private ResultadoEntrevista resultado;

    /**
     * Devuelve las notas de la entrevista.
     *
     * @return las notas, o texto vacio si no tiene
     */
    public String getNotas() {
        return notas == null ? "" : notas;
    }

    /**
     * Dos entrevistas son iguales si tienen el mismo id.
     *
     * @param otro el otro objeto
     * @return true si es la misma entrevista guardada
     */
    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        return otro instanceof Entrevista entrevista && id != null && id.equals(entrevista.id);
    }

    /**
     * Codigo hash a partir del id.
     *
     * @return el codigo hash
     */
    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

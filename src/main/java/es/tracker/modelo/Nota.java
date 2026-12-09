package es.tracker.modelo;

import jakarta.persistence.Column;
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
 * Nota personal sobre una candidatura. Sustituye al campo de texto notas de la
 * v2.0: ahora cada candidatura puede tener todas las notas que se quiera.
 * Los getters y setters los genera Lombok.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "nota")
public class Nota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_oferta", nullable = false)
    private Oferta oferta;

    @Column(name = "contenido", nullable = false, columnDefinition = "TEXT")
    private String contenido;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    /**
     * Dos notas son iguales si tienen el mismo id.
     *
     * @param otro el otro objeto
     * @return true si es la misma nota guardada
     */
    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        return otro instanceof Nota nota && id != null && id.equals(nota.id);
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

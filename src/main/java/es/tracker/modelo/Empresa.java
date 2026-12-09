package es.tracker.modelo;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Empresa a la que se han enviado candidaturas. Tiene sus candidaturas y sus
 * contactos en dos relaciones uno a muchos. Los getters y setters los genera Lombok.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "empresa")
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @Column(name = "nombre", nullable = false, unique = true, length = 100)
    private String nombre;

    @Column(name = "sector", nullable = false, length = 60)
    private String sector;

    @Column(name = "web")
    private String web;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDate fechaRegistro;

    @OneToMany(mappedBy = "empresa", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    private List<Oferta> ofertas = new ArrayList<>();

    @OneToMany(mappedBy = "empresa", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    private List<Contacto> contactos = new ArrayList<>();

    /**
     * Devuelve la web de la empresa.
     *
     * @return la web, o texto vacio si no tiene
     */
    public String getWeb() {
        return web == null ? "" : web;
    }

    /**
     * Dos empresas son iguales si tienen el mismo id.
     *
     * @param otro el otro objeto
     * @return true si es la misma empresa guardada
     */
    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        return otro instanceof Empresa empresa && id != null && id.equals(empresa.id);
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

    /**
     * El nombre es lo que se ve en los desplegables de la interfaz.
     *
     * @return el nombre de la empresa
     */
    @Override
    public String toString() {
        return nombre;
    }
}

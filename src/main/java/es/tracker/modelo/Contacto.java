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
 * Persona de contacto que trabaja en una empresa (recruiter, responsable tecnico...).
 * Tiene una relacion muchos a uno con {@link Empresa}. Los getters y setters los genera Lombok.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "contacto")
public class Contacto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "telefono", length = 30)
    private String telefono;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_empresa", nullable = false)
    private Empresa empresa;

    @Column(name = "puesto", length = 100)
    private String puesto;

    @Column(name = "fecha_contacto", nullable = false)
    private LocalDate fechaContacto;

    @Column(name = "notas", columnDefinition = "TEXT")
    private String notas;

    /**
     * Devuelve el correo del contacto.
     *
     * @return el correo, o texto vacio si no tiene
     */
    public String getEmail() {
        return email == null ? "" : email;
    }

    /**
     * Devuelve el telefono del contacto.
     *
     * @return el telefono, o texto vacio si no tiene
     */
    public String getTelefono() {
        return telefono == null ? "" : telefono;
    }

    /**
     * Devuelve el puesto del contacto en su empresa.
     *
     * @return el puesto, o texto vacio si no se sabe
     */
    public String getPuesto() {
        return puesto == null ? "" : puesto;
    }

    /**
     * Devuelve las notas sobre el contacto.
     *
     * @return las notas, o texto vacio si no tiene
     */
    public String getNotas() {
        return notas == null ? "" : notas;
    }

    /**
     * Dos contactos son iguales si tienen el mismo id.
     *
     * @param otro el otro objeto
     * @return true si es el mismo contacto guardado
     */
    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        return otro instanceof Contacto contacto && id != null && id.equals(contacto.id);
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

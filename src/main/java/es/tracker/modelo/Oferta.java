package es.tracker.modelo;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Candidatura a una oferta de empleo. Pertenece a una {@link Empresa} y tiene sus
 * entrevistas y sus notas en dos relaciones uno a muchos. Desde la v3.0 las notas
 * ya no son un texto, son entidades {@link Nota}. Los getters y setters los genera Lombok.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "oferta")
public class Oferta {

    /** Formato de las fechas en el CSV y en la interfaz (dd/MM/yyyy). */
    public static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @Column(name = "titulo", nullable = false, length = 150)
    private String titulo;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_empresa", nullable = false)
    private Empresa empresa;

    @Convert(converter = ConversorEstado.class)
    @Column(name = "estado", nullable = false, length = 20)
    private Estado estado;

    @Column(name = "fecha_postulacion", nullable = false)
    private LocalDate fechaPostulacion;

    @Column(name = "enlace")
    private String enlace;

    @Column(name = "descripcion", columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "salario")
    private Double salario;

    @OneToMany(mappedBy = "oferta", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("fecha ASC")
    private List<Entrevista> entrevistas = new ArrayList<>();

    @OneToMany(mappedBy = "oferta", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("fecha DESC")
    private List<Nota> notas = new ArrayList<>();

    /**
     * Añade una nota a la candidatura y deja enlazados los dos lados de la relacion.
     * Al guardar la candidatura se guarda tambien la nota.
     *
     * @param nota la nota nueva
     */
    public void addNota(Nota nota) {
        nota.setOferta(this);
        notas.add(nota);
    }

    /**
     * Devuelve el enlace de la oferta.
     *
     * @return el enlace, o texto vacio si no tiene
     */
    public String getEnlace() {
        return enlace == null ? "" : enlace;
    }

    /**
     * Devuelve la descripcion de la oferta.
     *
     * @return la descripcion, o texto vacio si no tiene
     */
    public String getDescripcion() {
        return descripcion == null ? "" : descripcion;
    }

    /**
     * Dos candidaturas son iguales si tienen el mismo id.
     *
     * @param otro el otro objeto
     * @return true si es la misma candidatura guardada
     */
    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        return otro instanceof Oferta oferta && id != null && id.equals(oferta.id);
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
     * Texto que se ve en los desplegables de la interfaz.
     *
     * @return por ejemplo "Programador Backend · Accenture"
     */
    @Override
    public String toString() {
        return titulo + " · " + (empresa == null ? "" : empresa.getNombre());
    }
}

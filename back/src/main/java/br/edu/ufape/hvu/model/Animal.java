package br.edu.ufape.hvu.model;

import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonIgnore;
import br.edu.ufape.hvu.model.enums.OrigemAnimal;
import br.edu.ufape.hvu.model.enums.TipoAnimal;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Inheritance(strategy = InheritanceType.JOINED)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor 
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString
public class Animal {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@EqualsAndHashCode.Include
	private long id;
	private String nome;
	private String sexo;
	private String alergias;
	private LocalDate dataNascimento;
	private String imagem;
	private boolean castrado;
	private double peso;
	@ManyToOne
	@ToString.Exclude
	private Raca raca;

	@Enumerated(EnumType.STRING)
	private OrigemAnimal origemAnimal;

	private boolean obito;

	private String codigoProntuario;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TipoAnimal tipo;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "tutor_id", insertable = false, updatable = false)
	@JsonIgnore
	@ToString.Exclude
	private Tutor tutor;
}

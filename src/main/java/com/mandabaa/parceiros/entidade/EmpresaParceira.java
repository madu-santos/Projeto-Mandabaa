package com.mandabaa.parceiros.entidade;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "empresa_parceira")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmpresaParceira {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 140)
    private String nome;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(length = 18, unique = true)
    private String cnpj;
}
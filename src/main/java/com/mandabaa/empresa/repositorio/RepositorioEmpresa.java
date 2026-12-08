package com.mandabaa.empresa.repositorio;

import com.mandabaa.empresa.entidade.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RepositorioEmpresa extends JpaRepository<Empresa, Long> {
    Optional<Empresa> findByEmail(String email);
    Optional<Empresa> findByCnpj(String cnpj);
    Optional<Empresa> findByEmailOrCnpj(String email, String cnpj);
    Optional<Empresa> findByNomeFantasiaIgnoreCase(String nomeFantasia);
    boolean existsByEmail(String email);
    boolean existsByNomeFantasiaIgnoreCase(String nomeFantasia);
    boolean existsByCnpj(String cnpj);
}

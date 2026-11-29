
package com.mandabaa.parceiros.repositorio;

import com.mandabaa.parceiros.entidade.EmpresaParceira;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepositorioEmpresaParceira
        extends JpaRepository<EmpresaParceira, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByCnpj(String cnpj);
}

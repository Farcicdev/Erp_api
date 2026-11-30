package farcic.dev.erp_gestao.estoque.repository;
import farcic.dev.erp_gestao.estoque.entity.VendaEstoque;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface VendaEstoqueRepository extends JpaRepository<VendaEstoque, Long> {
    Optional<VendaEstoque> findByLojaIdAndVendaId(Long lojaId, UUID vendaId);
    @org.springframework.data.jpa.repository.Query("select v from VendaEstoque v where v.lojaId=:loja and (:cancelada is null or (:cancelada=true and v.canceladoEm is not null) or (:cancelada=false and v.canceladoEm is null))")
    org.springframework.data.domain.Page<VendaEstoque> consultar(@org.springframework.data.repository.query.Param("loja") Long loja,
        @org.springframework.data.repository.query.Param("cancelada") Boolean cancelada, org.springframework.data.domain.Pageable pageable);

}

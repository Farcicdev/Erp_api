package farcic.dev.erp_gestao.estoque.repository;
import farcic.dev.erp_gestao.estoque.entity.VendaEstoque;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface VendaEstoqueRepository extends JpaRepository<VendaEstoque, Long> {
    Optional<VendaEstoque> findByLojaIdAndVendaId(Long lojaId, UUID vendaId);
}

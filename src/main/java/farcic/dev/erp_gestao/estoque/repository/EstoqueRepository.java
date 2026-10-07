package farcic.dev.erp_gestao.estoque.repository;
import farcic.dev.erp_gestao.estoque.entity.Estoque;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface EstoqueRepository extends JpaRepository<Estoque, Long> {
    Optional<Estoque> findByProduto_Id(Long produtoId);
}

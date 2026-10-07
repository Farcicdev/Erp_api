package farcic.dev.erp_gestao.estoque.repository;
import farcic.dev.erp_gestao.estoque.entity.MovimentacaoEstoque;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, Long> {
    Optional<MovimentacaoEstoque> findByEstoque_Produto_IdAndOperacaoId(Long produtoId, UUID operacaoId);
    Page<MovimentacaoEstoque> findByEstoque_Produto_Id(Long produtoId, Pageable pageable);
}

package farcic.dev.erp_gestao.estoque.service;

import farcic.dev.erp_gestao.estoque.dto.request.MovimentacaoEstoqueRequest;
import farcic.dev.erp_gestao.estoque.dto.response.*;
import farcic.dev.erp_gestao.estoque.entity.*;
import farcic.dev.erp_gestao.estoque.repository.*;
import farcic.dev.erp_gestao.loja.entity.Loja;
import farcic.dev.erp_gestao.produto.entity.Produto;
import farcic.dev.erp_gestao.produto.repository.ProdutoRepository;
import farcic.dev.erp_gestao.shared.exeception.ProdutoNotFoundException;
import farcic.dev.erp_gestao.user.repository.UsuarioRepository;
import farcic.dev.erp_gestao.user.service.AcessoLojaService;
import jakarta.persistence.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class EstoqueService {
    private final EstoqueRepository estoques;
    private final MovimentacaoEstoqueRepository movimentacoes;
    private final ProdutoRepository produtos;
    private final UsuarioRepository usuarios;
    private final AcessoLojaService acesso;
    private final EntityManager em;

    // Serializa as escritas por loja, inclusive a criação do primeiro saldo e reenvios.
    // Todos os caminhos de escrita do módulo devem adquirir este mesmo bloqueio.
    public void autorizarEBloquear(Long lojaId, String sub) {
        Loja loja = acesso.buscarLojaAutorizada(sub, lojaId);
        em.lock(loja, LockModeType.PESSIMISTIC_WRITE);
    }

    @Transactional(readOnly = true)
    public SaldoEstoqueResponse saldo(Long lojaId, Long produtoId, String sub) {
        acesso.buscarLojaAutorizada(sub, lojaId);
        produto(lojaId, produtoId);
        BigDecimal saldo = estoques.findByProduto_Id(produtoId).map(Estoque::getEstoqueAtual).orElse(BigDecimal.ZERO);
        return new SaldoEstoqueResponse(produtoId, saldo, saldo.signum() < 0);
    }

    @Transactional(readOnly = true)
    public Page<MovimentacaoEstoqueResponse> historico(Long lojaId, Long produtoId, String sub, Pageable pageable) {
        acesso.buscarLojaAutorizada(sub, lojaId);
        produto(lojaId, produtoId);
        return movimentacoes.findByEstoque_Produto_Id(produtoId, pageable).map(MovimentacaoEstoqueResponse::from);
    }

    @Transactional
    public MovimentacaoEstoqueResponse movimentar(Long lojaId, Long produtoId, String sub, MovimentacaoEstoqueRequest r) {
        autorizarEBloquear(lojaId, sub);
        return registrar(lojaId, produtoId, sub, r, OrigemMovimentacao.MANUAL, null);
    }

    // Usado também pelo recebimento de vendas dentro da mesma transação e bloqueio.
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public MovimentacaoEstoqueResponse registrar(Long lojaId, Long produtoId, String sub,
            MovimentacaoEstoqueRequest r, OrigemMovimentacao origem, UUID vendaId) {
        Produto produto = produto(lojaId, produtoId);
        var anterior = movimentacoes.findByEstoque_Produto_IdAndOperacaoId(produtoId, r.operacaoId());
        if (anterior.isPresent()) {
            var m = anterior.get();
            if (m.getTipo() != r.tipo() || m.getQuantidade().compareTo(r.quantidade()) != 0
                || m.getOrigem() != origem || !Objects.equals(m.getVendaId(), vendaId)
                || !m.getOcorridoEm().equals(r.ocorridoEm()) || !Objects.equals(m.getMotivo(), r.motivo())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Identificação da operação já utilizada com outros dados");
            }
            return MovimentacaoEstoqueResponse.from(m);
        }
        var usuario = usuarios.findByKeycloakSub(sub).filter(u -> Boolean.TRUE.equals(u.getAtivo()))
            .orElseThrow(() -> new AccessDeniedException("Usuário sem acesso"));
        Estoque estoque = estoques.findByProduto_Id(produtoId).orElseGet(() -> {
            Estoque novo = new Estoque(); novo.setProduto(produto); return estoques.save(novo);
        });
        BigDecimal antes = estoque.getEstoqueAtual();
        BigDecimal depois = r.tipo() == TipoMovimentacaoEstoque.ENTRADA
            ? antes.add(r.quantidade()) : antes.subtract(r.quantidade());
        if (depois.abs().compareTo(new BigDecimal("999999999999.999")) > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Saldo excede a capacidade permitida");
        MovimentacaoEstoque m = new MovimentacaoEstoque();
        m.setEstoque(estoque); m.setUsuario(usuario); m.setTipo(r.tipo()); m.setQuantidade(r.quantidade());
        m.setSaldoAnterior(antes); m.setSaldoPosterior(depois); m.setMotivo(r.motivo());
        m.setOperacaoId(r.operacaoId()); m.setOrigem(origem); m.setVendaId(vendaId); m.setOcorridoEm(r.ocorridoEm());
        estoque.setEstoqueAtual(depois);
        return MovimentacaoEstoqueResponse.from(movimentacoes.save(m));
    }

    private Produto produto(Long lojaId, Long produtoId) {
        // Produtos inativados continuam aceitando registros de operações já realizadas offline.
        return produtos.findByIdAndLojaId(produtoId, lojaId)
            .orElseThrow(() -> new ProdutoNotFoundException("Produto não encontrado nesta loja"));
    }
}

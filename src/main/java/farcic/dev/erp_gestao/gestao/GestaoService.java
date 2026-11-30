package farcic.dev.erp_gestao.gestao;

import farcic.dev.erp_gestao.user.service.AcessoLojaService;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GestaoService {
    private final AcessoLojaService acesso;
    private final NamedParameterJdbcTemplate jdbc;

    public enum FiltroSaldo { TODOS, NEGATIVO, BAIXO, ZERADO }
    public record ParametrosRequest(
        @DecimalMin("0") @Digits(integer = 13, fraction = 2) BigDecimal precoVenda,
        @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 3) BigDecimal estoqueMinimo,
        @NotNull @Min(0) Long versao) {}
    public record ProdutoGestao(Long produtoId, String codigoInterno, String descricao, String unidade,
        boolean ativo, BigDecimal saldo, BigDecimal estoqueMinimo, BigDecimal precoVenda, Long versao) {}
    public record Resumo(long produtosAtivos, long produtosInativos, long estoquesNegativos,
        long estoquesBaixos, long produtosSemPreco, long vendasRecebidas, long vendasCanceladas) {}

    private static final String FROM = """
        FROM produtos p LEFT JOIN estoque e ON e.produto_id=p.id
        LEFT JOIN produto_parametro g ON g.produto_id=p.id
        """;
    private static final String SELECT = """
        SELECT p.id, p.codigo_interno, p.descricao, p.unidade, p.ativo,
        COALESCE(e.estoque_atual,0) saldo, COALESCE(g.estoque_minimo,0) minimo,
        g.preco_venda, COALESCE(g.versao,0) versao
        """;

    public Page<ProdutoGestao> listar(Long lojaId, String sub, String busca, Boolean ativo, FiltroSaldo filtro, Pageable page) {
        acesso.buscarLojaAutorizada(sub, lojaId);
        var args = new MapSqlParameterSource("loja", lojaId)
            .addValue("busca", "%" + busca.toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%")
            .addValue("limit", page.getPageSize()).addValue("offset", page.getOffset());
        String where = " WHERE p.loja_id=:loja AND (lower(p.descricao) LIKE :busca ESCAPE '!' OR lower(p.codigo_interno) LIKE :busca ESCAPE '!' OR p.gtin LIKE :busca ESCAPE '!')";
        if (ativo != null) { where += " AND p.ativo=:ativo"; args.addValue("ativo", ativo); }
        where += switch (filtro) {
            case NEGATIVO -> " AND COALESCE(e.estoque_atual,0)<0";
            case BAIXO -> " AND COALESCE(e.estoque_atual,0)<COALESCE(g.estoque_minimo,0)";
            case ZERADO -> " AND COALESCE(e.estoque_atual,0)=0";
            default -> "";
        };
        long total = jdbc.queryForObject("SELECT count(*) " + FROM + where, args, Long.class);
        var itens = jdbc.query(SELECT + FROM + where + " ORDER BY p.id LIMIT :limit OFFSET :offset", args,
            (rs, n) -> new ProdutoGestao(rs.getLong("id"), rs.getString("codigo_interno"), rs.getString("descricao"),
                rs.getString("unidade"), rs.getBoolean("ativo"), rs.getBigDecimal("saldo"), rs.getBigDecimal("minimo"),
                rs.getBigDecimal("preco_venda"), rs.getLong("versao")));
        return new PageImpl<>(itens, page, total);
    }

    public ProdutoGestao produto(Long lojaId, Long produtoId, String sub) {
        acesso.buscarLojaAutorizada(sub, lojaId);
        return jdbc.query(SELECT + FROM + " WHERE p.loja_id=:loja AND p.id=:produto", Map.of("loja", lojaId, "produto", produtoId),
            (rs, n) -> new ProdutoGestao(rs.getLong("id"), rs.getString("codigo_interno"), rs.getString("descricao"),
                rs.getString("unidade"), rs.getBoolean("ativo"), rs.getBigDecimal("saldo"), rs.getBigDecimal("minimo"),
                rs.getBigDecimal("preco_venda"), rs.getLong("versao"))).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado nesta loja"));
    }

    @Transactional
    public ProdutoGestao atualizar(Long lojaId, Long produtoId, String sub, ParametrosRequest r) {
        produto(lojaId, produtoId, sub);
        var args = new MapSqlParameterSource("produto", produtoId).addValue("preco", r.precoVenda())
            .addValue("minimo", r.estoqueMinimo()).addValue("sub", sub).addValue("versao", r.versao());
        // Criação e atualização concorrem pelo mesmo registro; a versão inicial apresentada é zero.
        jdbc.update("""
            INSERT INTO produto_parametro(produto_id, estoque_minimo, versao, atualizado_em, atualizado_por)
            VALUES (:produto,0,0,now(),:sub) ON CONFLICT (produto_id) DO NOTHING
            """, args);
        int alterados = jdbc.update("""
            UPDATE produto_parametro SET preco_venda=:preco, estoque_minimo=:minimo,
            versao=versao+1, atualizado_em=now(), atualizado_por=:sub
            WHERE produto_id=:produto AND versao=:versao
            """, args);
        if (alterados != 1) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Os parâmetros foram alterados. Recarregue os dados antes de salvar novamente.");
        return produto(lojaId, produtoId, sub);
    }

    public Resumo resumo(Long lojaId, String sub) {
        acesso.buscarLojaAutorizada(sub, lojaId);
        return jdbc.queryForObject("""
            SELECT count(*) FILTER (WHERE p.ativo) ativos, count(*) FILTER (WHERE NOT p.ativo) inativos,
            count(*) FILTER (WHERE COALESCE(e.estoque_atual,0)<0) negativos,
            count(*) FILTER (WHERE p.ativo AND COALESCE(e.estoque_atual,0)<COALESCE(g.estoque_minimo,0)) baixos,
            count(*) FILTER (WHERE p.ativo AND g.preco_venda IS NULL) sem_preco,
            (SELECT count(*) FROM venda_estoque WHERE loja_id=:loja) vendas,
            (SELECT count(*) FROM venda_estoque WHERE loja_id=:loja AND cancelado_em IS NOT NULL) canceladas
            """ + FROM + " WHERE p.loja_id=:loja", Map.of("loja", lojaId),
            (rs, n) -> new Resumo(rs.getLong("ativos"), rs.getLong("inativos"), rs.getLong("negativos"),
                rs.getLong("baixos"), rs.getLong("sem_preco"), rs.getLong("vendas"), rs.getLong("canceladas")));
    }
}

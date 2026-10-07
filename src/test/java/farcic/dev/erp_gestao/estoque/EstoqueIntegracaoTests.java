package farcic.dev.erp_gestao.estoque;

import farcic.dev.erp_gestao.estoque.dto.request.*;
import farcic.dev.erp_gestao.estoque.entity.TipoMovimentacaoEstoque;
import farcic.dev.erp_gestao.estoque.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @ActiveProfiles("test") @AutoConfigureMockMvc
class EstoqueIntegracaoTests {
    @Autowired EstoqueService estoque;
    @Autowired VendaEstoqueService vendas;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired PlatformTransactionManager tm;
    Long loja, produto, cliente, revenda, usuario;
    String sub;
    Instant data = Instant.parse("2026-01-01T12:00:00Z");

    @BeforeEach void preparar() {
        sub = UUID.randomUUID().toString();
        String cnpj = String.format("%014d", Math.floorMod(UUID.randomUUID().getMostSignificantBits(), 100000000000000L));
        revenda = jdbc.queryForObject("INSERT INTO revenda(nome,email_contato,cnpj) VALUES ('Teste',?,?) RETURNING id", Long.class, sub+"@teste.local", cnpj);
        cliente = jdbc.queryForObject("INSERT INTO cliente(nome,revenda_id) VALUES ('Teste',?) RETURNING id", Long.class, revenda);
        loja = jdbc.queryForObject("INSERT INTO loja(nome,nome_fantasia,razao_social,cnpj,inscricao_estadual,regime_tributario,cliente_id) VALUES ('Teste','Teste','Teste',?,'123','SIMPLES_NACIONAL',?) RETURNING id", Long.class, cnpj, cliente);
        usuario = jdbc.queryForObject("INSERT INTO usuarios(keycloak_sub) VALUES (?) RETURNING id", Long.class, sub);
        jdbc.update("INSERT INTO usuario_cliente(usuario_id,cliente_id) VALUES (?,?)", usuario, cliente);
        produto = jdbc.queryForObject("INSERT INTO produtos(codigo_interno,descricao,unidade,ncm,loja_id) VALUES ('A','Teste','UN','12345678',?) RETURNING id", Long.class, loja);
    }
    @AfterEach void limpar() {
        jdbc.update("DELETE FROM venda_estoque_item WHERE venda_estoque_id IN (SELECT id FROM venda_estoque WHERE loja_id=?)", loja);
        jdbc.update("DELETE FROM venda_estoque WHERE loja_id=?", loja);
        jdbc.update("DELETE FROM movimentacao_estoque WHERE estoque_id IN (SELECT e.id FROM estoque e JOIN produtos p ON p.id=e.produto_id WHERE p.loja_id=?)", loja);
        jdbc.update("DELETE FROM estoque WHERE produto_id IN (SELECT id FROM produtos WHERE loja_id=?)", loja);
        jdbc.update("DELETE FROM produtos WHERE loja_id=?", loja);
        jdbc.update("DELETE FROM usuario_cliente WHERE usuario_id=?", usuario);
        jdbc.update("DELETE FROM usuarios WHERE id=?", usuario);
        jdbc.update("DELETE FROM loja WHERE id=?", loja);
        jdbc.update("DELETE FROM cliente WHERE id=?", cliente);
        jdbc.update("DELETE FROM revenda WHERE id=?", revenda);
    }
    MovimentacaoEstoqueRequest movimento(UUID id, TipoMovimentacaoEstoque tipo, String quantidade) {
        return new MovimentacaoEstoqueRequest(id,tipo,new BigDecimal(quantidade),data,"Conferência");
    }
    VendaEstoqueRequest venda(UUID id, String quantidade) {
        return new VendaEstoqueRequest(id,data,List.of(new VendaEstoqueRequest.Item(produto,new BigDecimal(quantidade))));
    }
    @Test void entradaSaidaHistoricoEReenvio() {
        assertThat(estoque.saldo(loja,produto,sub).saldo()).isEqualByComparingTo("0");
        var entrada = movimento(UUID.randomUUID(),TipoMovimentacaoEstoque.ENTRADA,"10");
        var primeira = estoque.movimentar(loja,produto,sub,entrada);
        assertThat(estoque.movimentar(loja,produto,sub,entrada).id()).isEqualTo(primeira.id());
        estoque.movimentar(loja,produto,sub,movimento(UUID.randomUUID(),TipoMovimentacaoEstoque.SAIDA,"2"));
        assertThat(estoque.saldo(loja,produto,sub).saldo()).isEqualByComparingTo("8");
        assertThat(estoque.historico(loja,produto,sub,org.springframework.data.domain.PageRequest.of(0,20)).getTotalElements()).isEqualTo(2);
        assertThatThrownBy(() -> estoque.movimentar(loja,produto,sub,movimento(entrada.operacaoId(),TipoMovimentacaoEstoque.ENTRADA,"11")))
            .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }
    @Test void vendaOfflineNegativaReenvioECancelamento() {
        var venda = venda(UUID.randomUUID(),"3");
        vendas.receber(loja,sub,venda);
        vendas.receber(loja,sub,venda);
        assertThat(estoque.saldo(loja,produto,sub).saldo()).isEqualByComparingTo("-3");
        assertThat(estoque.saldo(loja,produto,sub).divergente()).isTrue();
        var cancelamento = new CancelamentoEstoqueRequest(data.plusSeconds(60),"Cancelamento integral");
        vendas.cancelar(loja,venda.vendaId(),sub,cancelamento);
        vendas.cancelar(loja,venda.vendaId(),sub,cancelamento);
        vendas.receber(loja,sub,venda);
        assertThat(estoque.saldo(loja,produto,sub).saldo()).isEqualByComparingTo("0");
        assertThat(estoque.historico(loja,produto,sub,org.springframework.data.domain.PageRequest.of(0,20)).getTotalElements()).isEqualTo(2);
    }
    @Test void falhaNoSegundoItemDesfazVendaESaldo() {
        var r = new VendaEstoqueRequest(UUID.randomUUID(),data,List.of(
            new VendaEstoqueRequest.Item(produto,BigDecimal.ONE),new VendaEstoqueRequest.Item(-1L,BigDecimal.ONE)));
        assertThatThrownBy(() -> vendas.receber(loja,sub,r)).isInstanceOf(RuntimeException.class);
        assertThat(estoque.saldo(loja,produto,sub).saldo()).isEqualByComparingTo("0");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM venda_estoque WHERE loja_id=?",Long.class,loja)).isZero();
        assertThat(estoque.historico(loja,produto,sub,org.springframework.data.domain.PageRequest.of(0,20)).getTotalElements()).isZero();
    }
    @Test void reenviosConcorrentesDescontamUmaVez() throws Exception {
        var r = venda(UUID.randomUUID(),"2");
        try (var pool = Executors.newFixedThreadPool(2)) {
            CountDownLatch inicio = new CountDownLatch(1);
            Callable<Void> tarefa = () -> { inicio.await(); vendas.receber(loja,sub,r); return null; };
            var a=pool.submit(tarefa); var b=pool.submit(tarefa); inicio.countDown();
            a.get(15,TimeUnit.SECONDS); b.get(15,TimeUnit.SECONDS);
        }
        assertThat(estoque.saldo(loja,produto,sub).saldo()).isEqualByComparingTo("-2");
    }
    @Test void entradasConcorrentesSomamSemPerderSaldo() throws Exception {
        try (var pool = Executors.newFixedThreadPool(2)) {
            CountDownLatch inicio = new CountDownLatch(1);
            Callable<Void> tarefa = () -> { inicio.await(); estoque.movimentar(loja,produto,sub,movimento(UUID.randomUUID(),TipoMovimentacaoEstoque.ENTRADA,"5")); return null; };
            var a=pool.submit(tarefa); var b=pool.submit(tarefa); inicio.countDown();
            a.get(15,TimeUnit.SECONDS); b.get(15,TimeUnit.SECONDS);
        }
        assertThat(estoque.saldo(loja,produto,sub).saldo()).isEqualByComparingTo("10");
    }
    @Test void httpValidaDadosAutenticacaoEVinculo() throws Exception {
        String url="/lojas/"+loja+"/estoques/"+produto;
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        mvc.perform(get(url).with(jwt().jwt(j->j.subject(sub)).authorities(new SimpleGrantedAuthority("ROLE_OWNER"))))
            .andExpect(status().isForbidden());
        mvc.perform(get(url).with(jwt().jwt(j->j.subject("sem-vinculo")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN_CLIENTE"))))
            .andExpect(status().isForbidden());
        mvc.perform(post(url+"/movimentacoes").with(jwt().jwt(j->j.subject(sub)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN_CLIENTE")))
            .contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":0}"))
            .andExpect(status().isBadRequest());
        mvc.perform(get(url).with(jwt().jwt(j->j.subject(sub)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN_CLIENTE"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.saldo").value(0));
    }
    @Test void vendaAlteradaEProdutoInexistenteSaoRejeitados() {
        var r=venda(UUID.randomUUID(),"2"); vendas.receber(loja,sub,r);
        assertThatThrownBy(() -> vendas.receber(loja,sub,venda(r.vendaId(),"3")))
            .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThatThrownBy(() -> estoque.saldo(loja,-1L,sub))
            .isInstanceOf(farcic.dev.erp_gestao.shared.exeception.ProdutoNotFoundException.class);
        assertThat(estoque.saldo(loja,produto,sub).saldo()).isEqualByComparingTo("-2");
    }
    @Test void produtoDeOutraLojaNaoPodeSerMovimentado() {
        new TransactionTemplate(tm).executeWithoutResult(tx -> {
            String cnpj = String.format("%014d", Math.floorMod(UUID.randomUUID().getMostSignificantBits(), 100000000000000L));
            Long outra = jdbc.queryForObject("INSERT INTO loja(nome,nome_fantasia,razao_social,cnpj,inscricao_estadual,regime_tributario,cliente_id) VALUES ('Outra','Outra','Outra',?,'123','SIMPLES_NACIONAL',?) RETURNING id", Long.class,cnpj,cliente);
            Long outroProduto = jdbc.queryForObject("INSERT INTO produtos(codigo_interno,descricao,unidade,ncm,loja_id) VALUES ('B','Teste','UN','12345678',?) RETURNING id",Long.class,outra);
            assertThatThrownBy(() -> estoque.movimentar(loja,outroProduto,sub,movimento(UUID.randomUUID(),TipoMovimentacaoEstoque.ENTRADA,"1")))
                .isInstanceOf(farcic.dev.erp_gestao.shared.exeception.ProdutoNotFoundException.class);
            tx.setRollbackOnly();
        });
    }

    @Test void precisaoDaDataNaoQuebraReenvio() {
        var r = new MovimentacaoEstoqueRequest(UUID.randomUUID(),TipoMovimentacaoEstoque.ENTRADA,
            new BigDecimal("1.125"),Instant.parse("2026-01-01T12:00:00.123456789Z"),"Conferência");
        var primeira = estoque.movimentar(loja,produto,sub,r);
        assertThat(estoque.movimentar(loja,produto,sub,r).id()).isEqualTo(primeira.id());
        assertThat(estoque.saldo(loja,produto,sub).saldo()).isEqualByComparingTo("1.125");
    }

    @Test void httpRecebeVendaReenvioConflitoECancelamento() throws Exception {
        String url = "/lojas/"+loja+"/estoques/vendas";
        UUID id = UUID.randomUUID();
        String corpo = """
            {"vendaId":"%s","ocorridoEm":"2026-01-01T12:00:00Z","itens":[{"produtoId":%d,"quantidade":2}]}
            """.formatted(id,produto);
        var auth=jwt().jwt(j->j.subject(sub)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN_CLIENTE"));
        mvc.perform(post(url).with(auth).contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isOk()).andExpect(jsonPath("$.vendaId").value(id.toString()));
        mvc.perform(post(url).with(auth).contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isOk());
        mvc.perform(post(url).with(auth).contentType(MediaType.APPLICATION_JSON).content(corpo.replace("quantidade\":2","quantidade\":3")))
            .andExpect(status().isConflict());
        mvc.perform(post(url+"/"+id+"/cancelamento").with(auth).contentType(MediaType.APPLICATION_JSON).content("""
            {"ocorridoEm":"2026-01-01T12:01:00Z","motivo":"Cancelamento"}
            """))
            .andExpect(status().isOk()).andExpect(jsonPath("$.canceladoEm").isNotEmpty());
        assertThat(estoque.saldo(loja,produto,sub).saldo()).isEqualByComparingTo("0");
    }

}

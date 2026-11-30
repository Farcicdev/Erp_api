package farcic.dev.erp_gestao.estoque.service;
import farcic.dev.erp_gestao.estoque.dto.request.*;
import farcic.dev.erp_gestao.estoque.dto.response.VendaEstoqueResponse;
import farcic.dev.erp_gestao.estoque.entity.*;
import farcic.dev.erp_gestao.estoque.repository.VendaEstoqueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
@Service @RequiredArgsConstructor
public class VendaEstoqueService {
    private final EstoqueService estoque;
    private final VendaEstoqueRepository vendas;

    @Transactional
    public VendaEstoqueResponse receber(Long lojaId, String sub, VendaEstoqueRequest r) {
        estoque.autorizarEBloquear(lojaId, sub);
        if (r.itens().stream().map(VendaEstoqueRequest.Item::produtoId).distinct().count() != r.itens().size())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agrupe a quantidade de cada produto em um único item");
        var existente = vendas.findByLojaIdAndVendaId(lojaId, r.vendaId());
        if (existente.isPresent()) {
            var v = existente.get();
            boolean igual = v.getOcorridoEm().equals(r.ocorridoEm()) && v.getItens().size() == r.itens().size()
                && v.getItens().stream().allMatch(i -> r.itens().stream().anyMatch(j ->
                    i.getProdutoId().equals(j.produtoId()) && i.getQuantidade().compareTo(j.quantidade()) == 0));
            if (!igual) throw new ResponseStatusException(HttpStatus.CONFLICT, "Venda já recebida com outros dados");
            return VendaEstoqueResponse.from(v);
        }
        VendaEstoque v = new VendaEstoque();
        v.setLojaId(lojaId); v.setVendaId(r.vendaId()); v.setOcorridoEm(r.ocorridoEm()); v.setRecebidoEm(Instant.now());
        for (var item : r.itens()) {
            v.getItens().add(new VendaEstoque.Item(item.produtoId(), item.quantidade()));
            estoque.registrar(lojaId, item.produtoId(), sub,
                new MovimentacaoEstoqueRequest(operacao(r.vendaId(), item.produtoId(), "VENDA"),
                    TipoMovimentacaoEstoque.SAIDA, item.quantidade(), r.ocorridoEm(), "Venda recebida do PDV"),
                OrigemMovimentacao.VENDA, r.vendaId());
        }
        return VendaEstoqueResponse.from(vendas.save(v));
    }

    @Transactional
    public VendaEstoqueResponse cancelar(Long lojaId, UUID vendaId, String sub, CancelamentoEstoqueRequest r) {
        estoque.autorizarEBloquear(lojaId, sub);
        VendaEstoque v = vendas.findByLojaIdAndVendaId(lojaId, vendaId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Envie a venda antes do cancelamento"));
        if (v.getCanceladoEm() != null) {
            if (!v.getCanceladoEm().equals(r.ocorridoEm()) || !Objects.equals(v.getMotivoCancelamento(), r.motivo()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Cancelamento já recebido com outros dados");
            return VendaEstoqueResponse.from(v);
        }
        if (r.ocorridoEm().isBefore(v.getOcorridoEm()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cancelamento anterior à venda");
        for (var item : v.getItens()) {
            estoque.registrar(lojaId, item.getProdutoId(), sub,
                new MovimentacaoEstoqueRequest(operacao(vendaId, item.getProdutoId(), "CANCELAMENTO"),
                    TipoMovimentacaoEstoque.ENTRADA, item.getQuantidade(), r.ocorridoEm(), r.motivo()),
                OrigemMovimentacao.CANCELAMENTO, vendaId);
        }
        v.setCanceladoEm(r.ocorridoEm()); v.setMotivoCancelamento(r.motivo());
        return VendaEstoqueResponse.from(v);
    }

    private UUID operacao(UUID vendaId, Long produtoId, String tipo) {
        return UUID.nameUUIDFromBytes((tipo + ":" + vendaId + ":" + produtoId).getBytes(StandardCharsets.UTF_8));
    }

    private final farcic.dev.erp_gestao.user.service.AcessoLojaService acesso;

    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<VendaEstoqueResponse> listar(Long lojaId, String sub, Boolean cancelada, org.springframework.data.domain.Pageable page) {
        acesso.buscarLojaAutorizada(sub, lojaId);
        return vendas.consultar(lojaId, cancelada, page).map(VendaEstoqueResponse::from);
    }

    @Transactional(readOnly = true)
    public VendaEstoqueResponse consultar(Long lojaId, UUID vendaId, String sub) {
        acesso.buscarLojaAutorizada(sub, lojaId);
        return vendas.findByLojaIdAndVendaId(lojaId, vendaId).map(VendaEstoqueResponse::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Venda não encontrada nesta loja"));
    }

}

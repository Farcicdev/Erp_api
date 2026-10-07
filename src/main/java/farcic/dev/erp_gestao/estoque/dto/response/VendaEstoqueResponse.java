package farcic.dev.erp_gestao.estoque.dto.response;
import farcic.dev.erp_gestao.estoque.entity.VendaEstoque;
import farcic.dev.erp_gestao.estoque.dto.request.VendaEstoqueRequest;
import java.time.Instant;
import java.util.*;
public record VendaEstoqueResponse(UUID vendaId, Instant ocorridoEm, Instant recebidoEm,
    Instant canceladoEm, List<VendaEstoqueRequest.Item> itens) {
    public static VendaEstoqueResponse from(VendaEstoque v) {
        return new VendaEstoqueResponse(v.getVendaId(), v.getOcorridoEm(), v.getRecebidoEm(), v.getCanceladoEm(),
            v.getItens().stream().map(i -> new VendaEstoqueRequest.Item(i.getProdutoId(), i.getQuantidade())).toList());
    }
}

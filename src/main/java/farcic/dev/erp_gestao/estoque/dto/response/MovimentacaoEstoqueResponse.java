package farcic.dev.erp_gestao.estoque.dto.response;
import farcic.dev.erp_gestao.estoque.entity.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
public record MovimentacaoEstoqueResponse(Long id, Long produtoId, UUID operacaoId,
    TipoMovimentacaoEstoque tipo, OrigemMovimentacao origem, UUID vendaId,
    BigDecimal quantidade, BigDecimal saldoAnterior, BigDecimal saldoPosterior,
    String motivo, Long usuarioId, Instant ocorridoEm, Instant criadoEm) {
    public static MovimentacaoEstoqueResponse from(MovimentacaoEstoque m) {
        return new MovimentacaoEstoqueResponse(m.getId(), m.getEstoque().getProduto().getId(),
            m.getOperacaoId(), m.getTipo(), m.getOrigem(), m.getVendaId(), m.getQuantidade(),
            m.getSaldoAnterior(), m.getSaldoPosterior(), m.getMotivo(), m.getUsuario().getId(),
            m.getOcorridoEm(), m.getCriadoEm());
    }
}

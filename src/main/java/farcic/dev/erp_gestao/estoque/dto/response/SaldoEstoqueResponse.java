package farcic.dev.erp_gestao.estoque.dto.response;
import java.math.BigDecimal;
public record SaldoEstoqueResponse(Long produtoId, BigDecimal saldo, boolean divergente) {}

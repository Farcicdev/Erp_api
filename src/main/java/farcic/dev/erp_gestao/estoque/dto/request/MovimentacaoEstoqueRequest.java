package farcic.dev.erp_gestao.estoque.dto.request;
import farcic.dev.erp_gestao.estoque.entity.TipoMovimentacaoEstoque;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
public record MovimentacaoEstoqueRequest(
    @NotNull UUID operacaoId,
    @NotNull TipoMovimentacaoEstoque tipo,
    @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 12, fraction = 3) BigDecimal quantidade,
    @NotNull @PastOrPresent Instant ocorridoEm,
    @NotBlank @Size(max = 500) String motivo
) {
    public MovimentacaoEstoqueRequest {
        if (ocorridoEm != null) ocorridoEm = ocorridoEm.truncatedTo(java.time.temporal.ChronoUnit.MICROS);
    }
}

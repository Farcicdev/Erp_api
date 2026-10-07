package farcic.dev.erp_gestao.estoque.dto.request;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
public record VendaEstoqueRequest(@NotNull UUID vendaId, @NotNull @PastOrPresent Instant ocorridoEm,
    @NotEmpty @Size(max = 500) List<@NotNull @Valid Item> itens) {
    public VendaEstoqueRequest {
        if (ocorridoEm != null) ocorridoEm = ocorridoEm.truncatedTo(java.time.temporal.ChronoUnit.MICROS);
    }
    public record Item(@NotNull @Positive Long produtoId,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 12, fraction = 3) BigDecimal quantidade) {}
}

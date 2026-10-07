package farcic.dev.erp_gestao.estoque.dto.request;
import jakarta.validation.constraints.*;
import java.time.Instant;
public record CancelamentoEstoqueRequest(@NotNull @PastOrPresent Instant ocorridoEm,
        @NotBlank @Size(max = 500) String motivo) {
    public CancelamentoEstoqueRequest {
        if (ocorridoEm != null) ocorridoEm = ocorridoEm.truncatedTo(java.time.temporal.ChronoUnit.MICROS);
    }
}

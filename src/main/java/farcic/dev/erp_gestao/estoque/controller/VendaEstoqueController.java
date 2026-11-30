package farcic.dev.erp_gestao.estoque.controller;
import farcic.dev.erp_gestao.estoque.dto.request.*;
import farcic.dev.erp_gestao.estoque.dto.response.VendaEstoqueResponse;
import farcic.dev.erp_gestao.estoque.service.VendaEstoqueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
@RestController @RequiredArgsConstructor
@RequestMapping("/lojas/{lojaId}/estoques/vendas")
@PreAuthorize("hasRole('ADMIN_CLIENTE')")
public class VendaEstoqueController {
    private final VendaEstoqueService service;
    @PostMapping
    public VendaEstoqueResponse receber(@PathVariable Long lojaId, @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody VendaEstoqueRequest request) {
        return service.receber(lojaId, jwt.getSubject(), request);
    }
    @PostMapping("/{vendaId}/cancelamento")
    public VendaEstoqueResponse cancelar(@PathVariable Long lojaId, @PathVariable UUID vendaId,
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CancelamentoEstoqueRequest request) {
        return service.cancelar(lojaId, vendaId, jwt.getSubject(), request);
    }

    @GetMapping
    public org.springframework.data.domain.Page<VendaEstoqueResponse> listar(@PathVariable Long lojaId, @AuthenticationPrincipal Jwt jwt,
        @RequestParam(required=false) Boolean cancelada,
        @RequestParam(defaultValue="0") @jakarta.validation.constraints.Min(0) int page,
        @RequestParam(defaultValue="20") @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(100) int size) {
        return service.listar(lojaId, jwt.getSubject(), cancelada, org.springframework.data.domain.PageRequest.of(page, size,
            org.springframework.data.domain.Sort.by("recebidoEm", "id").descending()));
    }
    @GetMapping("/{vendaId}")
    public VendaEstoqueResponse consultar(@PathVariable Long lojaId, @PathVariable UUID vendaId, @AuthenticationPrincipal Jwt jwt) {
        return service.consultar(lojaId, vendaId, jwt.getSubject());
    }

}

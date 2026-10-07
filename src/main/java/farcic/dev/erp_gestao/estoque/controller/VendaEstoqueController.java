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
}

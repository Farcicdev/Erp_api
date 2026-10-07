package farcic.dev.erp_gestao.estoque.controller;
import farcic.dev.erp_gestao.estoque.dto.request.*;
import farcic.dev.erp_gestao.estoque.dto.response.*;
import farcic.dev.erp_gestao.estoque.service.EstoqueService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/lojas/{lojaId}/estoques/{produtoId}")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN_CLIENTE')")
public class EstoqueController {
    private final EstoqueService service;
    @GetMapping
    public SaldoEstoqueResponse saldo(@PathVariable Long lojaId, @PathVariable Long produtoId, @AuthenticationPrincipal Jwt jwt) {
        return service.saldo(lojaId, produtoId, jwt.getSubject());
    }
    @PostMapping("/movimentacoes")
    public MovimentacaoEstoqueResponse movimentar(@PathVariable Long lojaId, @PathVariable Long produtoId,
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MovimentacaoEstoqueRequest request) {
        return service.movimentar(lojaId, produtoId, jwt.getSubject(), request);
    }
    @GetMapping("/movimentacoes")
    public Page<MovimentacaoEstoqueResponse> historico(@PathVariable Long lojaId, @PathVariable Long produtoId,
            @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.historico(lojaId, produtoId, jwt.getSubject(), PageRequest.of(page, size, Sort.by("id").descending()));
    }
}

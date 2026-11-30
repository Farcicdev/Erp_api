package farcic.dev.erp_gestao.gestao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/lojas/{lojaId}/gestao")
@PreAuthorize("hasRole('ADMIN_CLIENTE')")
@RequiredArgsConstructor
public class GestaoController {
    private final GestaoService service;

    @GetMapping("/produtos")
    public Page<GestaoService.ProdutoGestao> listar(@PathVariable Long lojaId, @AuthenticationPrincipal Jwt jwt,
        @RequestParam(defaultValue="") @Size(max=255) String busca, @RequestParam(required=false) Boolean ativo,
        @RequestParam(defaultValue="TODOS") GestaoService.FiltroSaldo saldo,
        @RequestParam(defaultValue="0") @Min(0) int page, @RequestParam(defaultValue="20") @Min(1) @Max(100) int size) {
        return service.listar(lojaId, jwt.getSubject(), busca.trim(), ativo, saldo, PageRequest.of(page, size));
    }
    @GetMapping("/produtos/{produtoId}")
    public GestaoService.ProdutoGestao produto(@PathVariable Long lojaId, @PathVariable Long produtoId, @AuthenticationPrincipal Jwt jwt) {
        return service.produto(lojaId, produtoId, jwt.getSubject());
    }
    @PutMapping("/produtos/{produtoId}/parametros")
    public GestaoService.ProdutoGestao atualizar(@PathVariable Long lojaId, @PathVariable Long produtoId,
        @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GestaoService.ParametrosRequest request) {
        return service.atualizar(lojaId, produtoId, jwt.getSubject(), request);
    }
    @GetMapping("/resumo")
    public GestaoService.Resumo resumo(@PathVariable Long lojaId, @AuthenticationPrincipal Jwt jwt) {
        return service.resumo(lojaId, jwt.getSubject());
    }
}

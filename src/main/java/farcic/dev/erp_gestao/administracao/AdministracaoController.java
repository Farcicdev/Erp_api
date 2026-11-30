package farcic.dev.erp_gestao.administracao;

import farcic.dev.erp_gestao.revenda.dto.request.CriarRevendaRequest;
import farcic.dev.erp_gestao.revenda.dto.response.CriarRevendaResponse;
import farcic.dev.erp_gestao.cliente.dto.request.*;
import farcic.dev.erp_gestao.cliente.dto.response.ClienteResponse;
import farcic.dev.erp_gestao.loja.dto.request.LojaRequest;
import farcic.dev.erp_gestao.loja.dto.response.LojaResponse;
import farcic.dev.erp_gestao.user.dto.response.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/administracao/revendas")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN_REVENDA')")
public class AdministracaoController {
    private final AdministracaoService service;
    private Pageable page(int page, int size) { return PageRequest.of(page, size, Sort.by("id")); }

    @PutMapping("/{revenda}") @PreAuthorize("hasRole('OWNER')")
    public CriarRevendaResponse editarRevenda(@PathVariable Long revenda, @Valid @RequestBody CriarRevendaRequest r) {
        return service.editarRevenda(revenda, r);
    }
    @PatchMapping("/{revenda}/status") @PreAuthorize("hasRole('OWNER')")
    public void statusRevenda(@PathVariable Long revenda, @Valid @RequestBody ClienteStatusRequest r) {
        service.statusRevenda(revenda, r.ativo());
    }
    @GetMapping("/{revenda}/clientes")
    public Page<ClienteResponse> clientes(@PathVariable Long revenda, @AuthenticationPrincipal Jwt jwt,
        @RequestParam(defaultValue="0") @Min(0) int page, @RequestParam(defaultValue="20") @Min(1) @Max(100) int size) {
        return service.clientes(jwt.getSubject(), revenda, page(page,size));
    }
    @PutMapping("/{revenda}/clientes/{cliente}")
    public ClienteResponse editarCliente(@PathVariable Long revenda, @PathVariable Long cliente, @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody ClienteRequest r) { return service.editarCliente(jwt.getSubject(), revenda, cliente, r); }
    @GetMapping("/{revenda}/clientes/{cliente}/lojas")
    public Page<LojaResponse> lojas(@PathVariable Long revenda, @PathVariable Long cliente, @AuthenticationPrincipal Jwt jwt,
        @RequestParam(defaultValue="0") @Min(0) int page, @RequestParam(defaultValue="20") @Min(1) @Max(100) int size) {
        return service.lojas(jwt.getSubject(), revenda, cliente, page(page,size));
    }
    @PutMapping("/{revenda}/clientes/{cliente}/lojas/{loja}")
    public LojaResponse editarLoja(@PathVariable Long revenda, @PathVariable Long cliente, @PathVariable Long loja,
        @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody LojaRequest r) {
        return service.editarLoja(jwt.getSubject(), revenda, cliente, loja, r);
    }
    @GetMapping("/{revenda}/usuarios") @PreAuthorize("hasRole('OWNER')")
    public Page<UsuarioRevendaResponse> usuariosRevenda(@PathVariable Long revenda,
        @RequestParam(defaultValue="0") @Min(0) int page, @RequestParam(defaultValue="20") @Min(1) @Max(100) int size) {
        return service.usuariosRevenda(revenda, page(page,size));
    }
    @PatchMapping("/{revenda}/usuarios/{id}/status") @PreAuthorize("hasRole('OWNER')")
    public void statusUsuarioRevenda(@PathVariable Long revenda, @PathVariable Long id, @Valid @RequestBody ClienteStatusRequest r) {
        service.statusUsuarioRevenda(revenda, id, r.ativo());
    }
    @GetMapping("/{revenda}/clientes/{cliente}/usuarios")
    public Page<UsuarioClienteResponse> usuariosCliente(@PathVariable Long revenda, @PathVariable Long cliente,
        @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue="0") @Min(0) int page,
        @RequestParam(defaultValue="20") @Min(1) @Max(100) int size) {
        return service.usuariosCliente(jwt.getSubject(), revenda, cliente, page(page,size));
    }
    @PatchMapping("/{revenda}/clientes/{cliente}/usuarios/{id}/status")
    public void statusUsuarioCliente(@PathVariable Long revenda, @PathVariable Long cliente, @PathVariable Long id,
        @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ClienteStatusRequest r) {
        service.statusUsuarioCliente(jwt.getSubject(), revenda, cliente, id, r.ativo());
    }
}

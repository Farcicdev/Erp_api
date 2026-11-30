package farcic.dev.erp_gestao.administracao;

import farcic.dev.erp_gestao.revenda.repository.RevendaRepository;
import farcic.dev.erp_gestao.revenda.dto.request.CriarRevendaRequest;
import farcic.dev.erp_gestao.revenda.dto.response.CriarRevendaResponse;
import farcic.dev.erp_gestao.revenda.mapper.RevendaMapper;
import farcic.dev.erp_gestao.cliente.repository.ClienteRepository;
import farcic.dev.erp_gestao.cliente.dto.request.ClienteRequest;
import farcic.dev.erp_gestao.cliente.dto.response.ClienteResponse;
import farcic.dev.erp_gestao.cliente.mapper.ClienteMapper;
import farcic.dev.erp_gestao.loja.repository.LojaRepository;
import farcic.dev.erp_gestao.loja.dto.request.LojaRequest;
import farcic.dev.erp_gestao.loja.dto.response.LojaResponse;
import farcic.dev.erp_gestao.loja.mapper.LojaMapper;
import farcic.dev.erp_gestao.user.repository.*;
import farcic.dev.erp_gestao.user.dto.response.*;
import farcic.dev.erp_gestao.user.service.AcessoRevendaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdministracaoService {
    private final RevendaRepository revendas;
    private final ClienteRepository clientes;
    private final LojaRepository lojas;
    private final UsuarioRevendaRepository usuariosRevenda;
    private final UsuarioClienteRepository usuariosCliente;
    private final RevendaMapper revendaMapper;
    private final ClienteMapper clienteMapper;
    private final LojaMapper lojaMapper;
    private final AcessoRevendaService acesso;

    private ResponseStatusException ausente() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro não encontrado nesta organização"); }

    @Transactional
    public CriarRevendaResponse editarRevenda(Long id, CriarRevendaRequest r) {
        var v = revendas.findById(id).orElseThrow(this::ausente);
        v.setNome(r.nome()); v.setEmailContato(r.emailContato()); v.setCnpj(r.cnpj());
        return revendaMapper.toResponse(v);
    }
    @Transactional
    public void statusRevenda(Long id, boolean ativo) {
        revendas.findById(id).orElseThrow(this::ausente).setAtivo(ativo);
    }
    public Page<ClienteResponse> clientes(String sub, Long revenda, Pageable page) {
        acesso.validarAcesso(sub, revenda);
        return clientes.findAllByRevendaId(revenda, page).map(clienteMapper::toResponse);
    }
    @Transactional
    public ClienteResponse editarCliente(String sub, Long revenda, Long cliente, ClienteRequest r) {
        acesso.validarAcesso(sub, revenda);
        var c = clientes.findByIdAndRevendaId(cliente, revenda).orElseThrow(this::ausente);
        c.setNome(r.nome()); c.setEmailContato(r.emailContato()); c.setTelefone(r.telefone());
        return clienteMapper.toResponse(c);
    }
    public Page<LojaResponse> lojas(String sub, Long revenda, Long cliente, Pageable page) {
        acesso.validarAcesso(sub, revenda);
        clientes.findByIdAndRevendaId(cliente, revenda).orElseThrow(this::ausente);
        return lojas.findAllByCliente_IdAndCliente_Revenda_Id(cliente, revenda, page).map(lojaMapper::toResponse);
    }
    @Transactional
    public LojaResponse editarLoja(String sub, Long revenda, Long cliente, Long loja, LojaRequest r) {
        acesso.validarAcesso(sub, revenda);
        var l = lojas.findByIdAndCliente_IdAndCliente_Revenda_Id(loja, cliente, revenda).orElseThrow(this::ausente);
        l.setNome(r.nome()); l.setNomeFantasia(r.nomeFantasia()); l.setRazaoSocial(r.razaoSocial());
        l.setCnpj(r.cnpj()); l.setInscricaoEstadual(r.inscricaoEstadual()); l.setRegimeTributario(r.regimeTributario());
        return lojaMapper.toResponse(l);
    }
    public Page<UsuarioRevendaResponse> usuariosRevenda(Long revenda, Pageable page) {
        revendas.findById(revenda).orElseThrow(this::ausente);
        return usuariosRevenda.findAllByRevenda_Id(revenda, page).map(v -> new UsuarioRevendaResponse(v.getId(),
            v.getUsuario().getId(), v.getUsuario().getKeycloakSub(), revenda, v.getAtivo()));
    }
    public Page<UsuarioClienteResponse> usuariosCliente(String sub, Long revenda, Long cliente, Pageable page) {
        acesso.validarAcesso(sub, revenda);
        clientes.findByIdAndRevendaId(cliente, revenda).orElseThrow(this::ausente);
        return usuariosCliente.findAllByCliente_Id(cliente, page).map(v -> new UsuarioClienteResponse(v.getId(),
            v.getUsuario().getId(), v.getUsuario().getKeycloakSub(), cliente, v.getAtivo()));
    }
    @Transactional
    public void statusUsuarioRevenda(Long revenda, Long id, boolean ativo) {
        var v = usuariosRevenda.findById(id).filter(u -> u.getRevenda().getId().equals(revenda)).orElseThrow(this::ausente);
        v.setAtivo(ativo);
    }
    @Transactional
    public void statusUsuarioCliente(String sub, Long revenda, Long cliente, Long id, boolean ativo) {
        acesso.validarAcesso(sub, revenda);
        clientes.findByIdAndRevendaId(cliente, revenda).orElseThrow(this::ausente);
        var v = usuariosCliente.findById(id).filter(u -> u.getCliente().getId().equals(cliente)).orElseThrow(this::ausente);
        v.setAtivo(ativo);
    }
}

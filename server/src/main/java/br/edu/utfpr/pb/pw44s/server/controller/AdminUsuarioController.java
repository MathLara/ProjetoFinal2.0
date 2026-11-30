package br.edu.utfpr.pb.pw44s.server.controller;

import br.edu.utfpr.pb.pw44s.server.dto.AtivoRequest;
import br.edu.utfpr.pb.pw44s.server.dto.PageResponse;
import br.edu.utfpr.pb.pw44s.server.dto.PerfilRequest;
import br.edu.utfpr.pb.pw44s.server.dto.UsuarioAdminDTO;
import br.edu.utfpr.pb.pw44s.server.service.UsuarioAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Administração - Usuários")
@RestController
@RequestMapping("admin/usuarios")
public class AdminUsuarioController {

    private final UsuarioAdminService usuarioService;

    public AdminUsuarioController(UsuarioAdminService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Operation(summary = "Lista usuários (paginado)",
            description = "Filtros: busca (nome ou e-mail) e ativo. Paginação e ordenação no servidor: "
                    + "?page=0&size=10&sort=nome,asc (campos: id, nome, email, ativo).")
    @GetMapping
    public ResponseEntity<PageResponse<UsuarioAdminDTO>> listar(@RequestParam(required = false) String busca,
                                                                @RequestParam(required = false) Boolean ativo,
                                                                Pageable pageable) {
        return ResponseEntity.ok(usuarioService.listar(busca, ativo, pageable));
    }

    @Operation(summary = "Ativa ou desativa um usuário",
            description = "Para ativar, o usuário precisa ter um perfil. Ao ativar, ele é avisado por e-mail.")
    @PutMapping("{id}/ativo")
    public ResponseEntity<UsuarioAdminDTO> alterarAtivo(@PathVariable Long id,
                                                        @RequestBody @Valid AtivoRequest request,
                                                        Authentication authentication) {
        return ResponseEntity.ok(usuarioService.alterarAtivo(id, request.ativo(), authentication.getName()));
    }

    @Operation(summary = "Atribui o perfil do usuário", description = "ADMIN, OPERADOR, VISUALIZADOR ou CLIENTE.")
    @PutMapping("{id}/perfil")
    public ResponseEntity<UsuarioAdminDTO> alterarPerfil(@PathVariable Long id,
                                                         @RequestBody @Valid PerfilRequest request,
                                                         Authentication authentication) {
        return ResponseEntity.ok(usuarioService.alterarPerfil(id, request.perfil(), authentication.getName()));
    }
}

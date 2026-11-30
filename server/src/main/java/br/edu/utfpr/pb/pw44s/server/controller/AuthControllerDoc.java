package br.edu.utfpr.pb.pw44s.server.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Authentication")
@RestController
@RequestMapping
public class AuthControllerDoc {

    @Operation(
            summary = "Realiza o login",
            description = "Endpoint de autenticação do Spring Security. Recebe username e password e retorna o token JWT e os dados do usuário (incluindo as permissões).",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Login realizado com sucesso",
                            content = @Content(mediaType = "application/json",
                                    schema = @Schema(example = "{\"token\": \"jwt-token-here\", \"user\": {\"displayName\": \"Administrador\", \"username\": \"admin\", \"authorities\": [{\"authority\": \"ROLE_ADMIN\"}]}}"))),
                    @ApiResponse(responseCode = "401", description = "Credenciais inválidas")
            }
    )
    @PostMapping("/login")
    public void login(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Credenciais de login",
                    required = true,
                    content = @Content(schema = @Schema(example = "{\"username\": \"admin\", \"password\": \"Senha123\"}"))
            )
            @RequestBody Object body) {
        throw new IllegalStateException("Método apenas para documentação do Swagger.");
    }
}

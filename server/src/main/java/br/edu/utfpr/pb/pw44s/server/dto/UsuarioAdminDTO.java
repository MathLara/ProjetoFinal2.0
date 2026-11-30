package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.AuthProvider;
import br.edu.utfpr.pb.pw44s.server.model.enums.Perfil;

public record UsuarioAdminDTO(Long id, String nome, String email, Perfil perfil, boolean ativo, AuthProvider provider) {
}

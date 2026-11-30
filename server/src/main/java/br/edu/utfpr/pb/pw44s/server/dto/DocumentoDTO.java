package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.enums.TipoDocumento;

import java.time.LocalDateTime;

public record DocumentoDTO(Long id,
                           TipoDocumento tipo,
                           String nomeArquivo,
                           String contentType,
                           Long tamanho,
                           String usuarioNome,
                           LocalDateTime dataUpload) {
}

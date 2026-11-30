package br.edu.utfpr.pb.pw44s.server.error;

public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}

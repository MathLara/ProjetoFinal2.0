package br.edu.utfpr.pb.pw44s.server.error;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}

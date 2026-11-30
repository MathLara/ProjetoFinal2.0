package br.edu.utfpr.pb.pw44s.server.error;

public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}

package com.example.demo.controller;

/**
 * Exception levée lorsqu'une session n'est pas trouvée.
 */
public class SessionNotFoundException extends RuntimeException {
    
    /**
     * Constructeur avec un message d'erreur spécifique.
     * @param message le message d'erreur
     */
    public SessionNotFoundException(String message) {
        super(message);
    }
    
    /**
     * Constructeur avec un message d'erreur et une cause.
     * @param message le message d'erreur
     * @param cause la cause de l'exception
     */
    public SessionNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
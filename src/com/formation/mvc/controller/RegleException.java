package com.formation.mvc.controller;

/** Demande refusée : le message est montré tel quel à l'utilisateur. */
public class RegleException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public RegleException(String message) {
        super(message);
    }
}

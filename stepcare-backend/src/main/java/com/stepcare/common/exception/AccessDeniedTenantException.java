package com.stepcare.common.exception;

/** Lançada quando o usuário autenticado tenta acessar um recurso fora da própria família/vínculo. */
public class AccessDeniedTenantException extends RuntimeException {

    public AccessDeniedTenantException(String message) {
        super(message);
    }
}

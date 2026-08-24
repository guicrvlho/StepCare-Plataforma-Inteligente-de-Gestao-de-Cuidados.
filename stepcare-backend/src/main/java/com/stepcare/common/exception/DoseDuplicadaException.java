package com.stepcare.common.exception;

/** Lançada pela trava de dose dupla: já existe um registro OK para o medicamento/horário informado. */
public class DoseDuplicadaException extends RuntimeException {

    public DoseDuplicadaException(String message) {
        super(message);
    }
}

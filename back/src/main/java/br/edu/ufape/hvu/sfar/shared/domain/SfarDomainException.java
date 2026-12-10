package br.edu.ufape.hvu.sfar.shared.domain;

import br.edu.ufape.hvu.exception.types.BusinessException;

@SuppressWarnings("serial")
public class SfarDomainException extends BusinessException {

    public SfarDomainException(String code, String message) {
        super(code, message);
    }

    public SfarDomainException(String message) {
        super("SFAR-001", message);
    }
}

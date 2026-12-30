package com.info.voyage.banque;

/** La demande est partie, mais la banque n'a pas répondu : on ne sait pas si le client a été débité. */
public class PaiementIncertainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PaiementIncertainException() {
        super("La banque n'a pas répondu à temps.");
    }
}

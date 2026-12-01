package com.hiddenword.enums;

/**
 * Perfiles de usuario. Los valores numéricos son los mismos que se guardan
 * en la columna user.profile de la base de datos.
 */
public enum Profile {
    ADMIN(0),
    PLAYER(1);

    private final int value;

    Profile(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    /**
     * Convierte el número guardado en la BD al enum (equivalente a Profile(valor) en Python).
     *
     * @param value 0 o 1.
     * @return El perfil correspondiente.
     */
    public static Profile fromValue(int value) {
        for (Profile p : values()) {
            if (p.value == value) {
                return p;
            }
        }
        throw new IllegalArgumentException("Perfil desconocido: " + value);
    }
}

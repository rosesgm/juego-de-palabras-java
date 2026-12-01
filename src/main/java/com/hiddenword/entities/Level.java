package com.hiddenword.entities;

import com.hiddenword.security.Crypto;

/**
 * Entidad que representa un nivel del juego.
 * La palabra secreta (word) se guarda cifrada con Fernet.
 */
public class Level {

    private final Integer id;
    private final int levelNumber;
    private final String title;
    private final String imageFilename;
    private final String hint;
    private final String word;

    public Level(Integer id, int levelNumber, String title,
                 String imageFilename, String hint, String word) {
        this.id = id;
        this.levelNumber = levelNumber;
        this.title = title;
        this.imageFilename = imageFilename;
        this.hint = hint;
        this.word = word;
    }

    /**
     * Descifra la palabra del nivel y la compara con la respuesta del jugador,
     * ignorando mayúsculas y espacios extra.
     *
     * @param answer Respuesta ingresada por el jugador.
     * @param crypto Servicio de cifrado.
     * @return true si la respuesta es correcta.
     */
    public boolean checkAnswer(String answer, Crypto crypto) {
        if (answer == null) {
            return false;
        }
        try {
            String secret = crypto.decrypt(word);
            return secret.trim().equalsIgnoreCase(answer.trim());
        } catch (IllegalArgumentException e) {
            // La palabra en la BD no está cifrada con la SECRET_KEY actual
            // (por ejemplo, el 'palabra' de los datos de ejemplo).
            System.err.println("No se pudo descifrar la palabra del nivel "
                    + levelNumber + ": configúrala desde el panel de admin.");
            return false;
        }
    }

    /**
     * Pista extra del modo fácil: la primera letra y un guion por cada letra restante.
     * Por ejemplo "Twilight" → "T _ _ _ _ _ _ _" y "rainbow dash" → "R _ _ _ _ _ _   _ _ _ _".
     *
     * @param crypto Servicio de cifrado.
     * @return El patrón, o null si la palabra no se pudo descifrar.
     */
    public String revealPattern(Crypto crypto) {
        String secret;
        try {
            secret = crypto.decrypt(word).trim();
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (secret.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(Character.toUpperCase(secret.charAt(0)));
        for (int i = 1; i < secret.length(); i++) {
            sb.append(Character.isWhitespace(secret.charAt(i)) ? "  " : " _");
        }
        return sb.toString();
    }

    public Integer getId() {
        return id;
    }

    public int getLevelNumber() {
        return levelNumber;
    }

    public String getTitle() {
        return title;
    }

    public String getImageFilename() {
        return imageFilename;
    }

    public String getHint() {
        return hint;
    }

    public String getWord() {
        return word;
    }
}

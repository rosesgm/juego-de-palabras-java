package com.hiddenword.persistence;

import com.hiddenword.entities.Level;
import com.hiddenword.security.Crypto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a la tabla level (los métodos estáticos de Level en la versión Python).
 */
@Repository
public class LevelRepository {

    private static final RowMapper<Level> MAPPER = (rs, rowNum) -> new Level(
            rs.getInt("id"),
            rs.getInt("level_number"),
            rs.getString("title"),
            rs.getString("image_filename"),
            rs.getString("hint"),
            rs.getString("word"));

    private final JdbcTemplate jdbc;
    private final Crypto crypto;

    public LevelRepository(JdbcTemplate jdbc, Crypto crypto) {
        this.jdbc = jdbc;
        this.crypto = crypto;
    }

    /**
     * Guarda un nuevo nivel cifrando la palabra secreta.
     *
     * @return true si se guardó correctamente.
     */
    public boolean save(int levelNumber, String title, String imageFilename, String hint, String word) {
        try {
            jdbc.update("INSERT INTO `level` (level_number, title, image_filename, hint, word) "
                            + "VALUES (?, ?, ?, ?, ?)",
                    levelNumber, title, imageFilename, hint, crypto.encrypt(word));
            return true;
        } catch (Exception e) {
            System.err.println("Error al guardar el nivel: " + e.getMessage());
            return false;
        }
    }

    /** Todos los niveles ordenados por número. */
    public List<Level> getAll() {
        return jdbc.query("SELECT * FROM `level` ORDER BY level_number ASC", MAPPER);
    }

    /** Un nivel por su número, o null si no existe. */
    public Level getByNumber(int levelNumber) {
        List<Level> rows = jdbc.query("SELECT * FROM `level` WHERE level_number = ? LIMIT 1",
                MAPPER, levelNumber);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /**
     * Actualiza la pista y la palabra secreta de un nivel.
     *
     * @return true si se actualizó algún nivel.
     */
    public boolean update(int levelNumber, String hint, String word) {
        try {
            int rows = jdbc.update("UPDATE `level` SET hint = ?, word = ? WHERE level_number = ?",
                    hint, crypto.encrypt(word), levelNumber);
            return rows > 0;
        } catch (Exception e) {
            System.err.println("Error al actualizar el nivel: " + e.getMessage());
            return false;
        }
    }

    /**
     * Actualiza solo la pista (cuando el admin deja la palabra vacía).
     *
     * @return true si se actualizó algún nivel.
     */
    public boolean updateHint(int levelNumber, String hint) {
        try {
            int rows = jdbc.update("UPDATE `level` SET hint = ? WHERE level_number = ?", hint, levelNumber);
            return rows > 0;
        } catch (Exception e) {
            System.err.println("Error al actualizar la pista: " + e.getMessage());
            return false;
        }
    }
}

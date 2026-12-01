package com.hiddenword.persistence;

import com.hiddenword.entities.User;
import com.hiddenword.enums.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a la tabla user (los métodos estáticos de User en la versión Python).
 * JdbcTemplate abre y cierra la conexión solo, como hacía get_connection() + close().
 */
@Repository
public class UserRepository {

    private static final String SELECT_FIELDS = "SELECT id, name, email, password, profile FROM `user` ";

    private static final RowMapper<User> MAPPER = (rs, rowNum) -> new User(
            rs.getInt("id"),
            rs.getString("name"),
            rs.getString("email"),
            rs.getString("password"),
            Profile.fromValue(rs.getInt("profile")));

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public UserRepository(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Guarda un nuevo usuario hasheando su contraseña.
     *
     * @return true si se guardó correctamente.
     */
    public boolean save(String name, String email, String password, Profile profile) {
        try {
            String hash = passwordEncoder.encode(password);
            jdbc.update("INSERT INTO `user` (name, email, password, profile) VALUES (?, ?, ?, ?)",
                    name, email, hash, profile.getValue());
            return true;
        } catch (Exception e) {
            System.err.println("Error al guardar el usuario: " + e.getMessage());
            return false;
        }
    }

    /**
     * Verifica las credenciales de inicio de sesión.
     *
     * @return El usuario si el correo y la contraseña son correctos, null si no.
     */
    public User checkLogin(String email, String password) {
        User user = getByEmail(email);
        if (user != null && passwordEncoder.matches(password, user.getPassword())) {
            return user;
        }
        return null;
    }

    public User getById(int id) {
        return first(jdbc.query(SELECT_FIELDS + "WHERE id = ?", MAPPER, id));
    }

    public User getByEmail(String email) {
        if (email == null) {
            return null;
        }
        return first(jdbc.query(SELECT_FIELDS + "WHERE email = ?", MAPPER, email));
    }

    private static User first(List<User> users) {
        return users.isEmpty() ? null : users.get(0);
    }
}

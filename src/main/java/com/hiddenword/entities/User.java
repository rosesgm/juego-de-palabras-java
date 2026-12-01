package com.hiddenword.entities;

import com.hiddenword.enums.Profile;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Entidad que representa a un usuario del sistema.
 * Implementa UserDetails para integrarse con Spring Security
 * (lo mismo que hacía UserMixin con Flask-Login).
 */
public class User implements UserDetails {

    private final int id;
    private final String name;
    private final String email;
    private final String password;
    private final Profile profile;

    public User(int id, String name, String email, String password, Profile profile) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.profile = profile;
    }

    /**
     * Verifica si el usuario tiene rol de Administrador.
     *
     * @return true si el perfil es ADMIN.
     */
    public boolean isAdmin() {
        return profile == Profile.ADMIN;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public Profile getProfile() {
        return profile;
    }

    // ----- Métodos requeridos por Spring Security -----

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + profile.name()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    /** Spring Security usa el "username" para identificar al usuario; aquí es el correo. */
    @Override
    public String getUsername() {
        return email;
    }
}

package com.allstocker.auth.domain.entities;

import com.allstocker.auth.domain.enums.Perfil;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "usuario")
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Usuario {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @EqualsAndHashCode.Include
    private UUID id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(nullable = false)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Perfil perfil;

    @Column(nullable = false)
    private boolean ativo = true;

    public static Usuario criar(String nome, String email, String senhaHash, Perfil perfil) {
        Usuario usuario = new Usuario();
        usuario.nome = nome;
        usuario.email = normalizar(email);
        usuario.senhaHash = senhaHash;
        usuario.perfil = perfil;
        return usuario;
    }

    public void atualizar(String nome, String email, Perfil perfil, boolean ativo) {
        this.nome = nome;
        this.email = normalizar(email);
        this.perfil = perfil;
        this.ativo = ativo;
    }

    public void desativar() {
        this.ativo = false;
    }

    public static String normalizar(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}

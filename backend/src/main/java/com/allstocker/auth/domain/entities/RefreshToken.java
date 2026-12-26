package com.allstocker.auth.domain.entities;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_token")
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @EqualsAndHashCode.Include
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    private Usuario usuario;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    @Column(name = "revogado", nullable = false)
    private boolean revogado = false;

    public static RefreshToken criar(Usuario usuario, String tokenHash, Instant criadoEm, Instant expiraEm) {
        RefreshToken token = new RefreshToken();
        token.usuario = usuario;
        token.tokenHash = tokenHash;
        token.criadoEm = criadoEm;
        token.expiraEm = expiraEm;
        return token;
    }

    public boolean valido(Instant agora) {
        return !revogado && expiraEm.isAfter(agora) && usuario.isAtivo();
    }

    public void revogar() {
        revogado = true;
    }
}

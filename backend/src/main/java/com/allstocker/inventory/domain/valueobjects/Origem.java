package com.allstocker.inventory.domain.valueobjects;

import java.util.UUID;

public record Origem(
        String tipo,
        UUID id,
        UUID usuarioId,
        String motivo
) {}

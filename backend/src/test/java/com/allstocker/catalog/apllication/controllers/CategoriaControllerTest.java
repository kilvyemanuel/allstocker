package com.allstocker.catalog.apllication.controllers;

import com.allstocker.catalog.application.controllers.CategoriaController;
import com.allstocker.catalog.application.dtos.CategoriaRequest;
import com.allstocker.catalog.application.dtos.CategoriaResponse;
import com.allstocker.catalog.application.services.CategoriaService;
import com.allstocker.catalog.infrastructure.repositories.CategoriaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CategoriaControllerTest {

    @Mock
    CategoriaRepository repository;

    @Mock
    CategoriaService service;

    @InjectMocks
    CategoriaController controller;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void postDeveRetornar201() throws Exception {
        when(service.criarCategoria(new CategoriaRequest("Bebidas")))
                .thenReturn(new CategoriaResponse(UUID.randomUUID(), "Bebidas"));

        mockMvc.perform(post("/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Bebidas\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Bebidas"));
    }

    @Test
    void postComNomeVazioDeveRetornar400() throws Exception {
        mockMvc.perform(post("/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
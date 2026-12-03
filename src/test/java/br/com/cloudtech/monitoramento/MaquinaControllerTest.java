package br.com.cloudtech.monitoramento;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class MaquinaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String MAQUINA_JSON = """
            {
              "nome": "Prensa Hidráulica 10",
              "tipo": "Prensa",
              "setor": "Estamparia",
              "status": "em operação"
            }
            """;

    @Test
    @DisplayName("a) Página inicial responde HTTP 200")
    void paginaInicialRespondeCorretamente() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagem", notNullValue()));
    }

    @Test
    @DisplayName("b) /status retorna aplicação online")
    void statusRetornaOnline() throws Exception {
        mockMvc.perform(get("/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("online"))
                .andExpect(jsonPath("$.mensagem").value("Aplicação de monitoramento em execução"));
    }

    @Test
    @DisplayName("/versao retorna a versão da aplicação")
    void versaoRetornaVersao() throws Exception {
        mockMvc.perform(get("/versao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versao").value("1.0.0"));
    }

    @Test
    @DisplayName("c) Cadastrar máquina retorna HTTP 201")
    void cadastrarMaquina() throws Exception {
        mockMvc.perform(post("/maquinas/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MAQUINA_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.nome").value("Prensa Hidráulica 10"))
                .andExpect(jsonPath("$.tipo").value("Prensa"))
                .andExpect(jsonPath("$.setor").value("Estamparia"))
                .andExpect(jsonPath("$.status").value("em operação"));
    }

    @Test
    @DisplayName("f) Cadastro sem campos obrigatórios retorna HTTP 400")
    void cadastrarMaquinaInvalida() throws Exception {
        mockMvc.perform(post("/maquinas/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Sem tipo\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("d) Listar máquinas cadastradas retorna HTTP 200 e uma lista")
    void listarMaquinas() throws Exception {
        mockMvc.perform(get("/maquinas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$[0].nome").value("Máquina CNC 01"));
    }

    @Test
    @DisplayName("Buscar máquina por id existente retorna HTTP 200")
    void buscarMaquinaPorId() throws Exception {
        mockMvc.perform(get("/maquinas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("f) Buscar máquina inexistente retorna HTTP 404")
    void buscarMaquinaInexistente() throws Exception {
        mockMvc.perform(get("/maquinas/9999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Atualizar máquina (PUT) retorna HTTP 200 com os novos dados")
    void atualizarMaquina() throws Exception {
        mockMvc.perform(put("/maquinas/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Injetora 03", "tipo": "Injetora",
                                 "setor": "Plásticos", "status": "em operação"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("em operação"));
    }

    @Test
    @DisplayName("Excluir máquina (DELETE) retorna HTTP 204 e depois 404")
    void excluirMaquina() throws Exception {
        String resposta = mockMvc.perform(post("/maquinas/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MAQUINA_JSON))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = resposta.replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(delete("/maquinas/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/maquinas/" + id)).andExpect(status().isNotFound());
    }
}

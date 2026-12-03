package br.com.cloudtech.monitoramento;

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
class ProducaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String PRODUCAO_JSON = """
            {
              "maquinaId": 1,
              "consumoKw": 12.5,
              "horarioAcionamento": "08:30",
              "pecasProduzidas": 150
            }
            """;

    @Test
    @DisplayName("e) Registrar dados de produção retorna HTTP 201 e armazena consumo, horário e peças")
    void registrarProducao() throws Exception {
        mockMvc.perform(post("/producao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PRODUCAO_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.maquinaId").value(1))
                .andExpect(jsonPath("$.consumoKw").value(12.5))
                .andExpect(jsonPath("$.horarioAcionamento").value("08:30"))
                .andExpect(jsonPath("$.pecasProduzidas").value(150));
    }

    @Test
    @DisplayName("f) Registrar produção para máquina inexistente retorna HTTP 400")
    void registrarProducaoMaquinaInexistente() throws Exception {
        mockMvc.perform(post("/producao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PRODUCAO_JSON.replace("\"maquinaId\": 1", "\"maquinaId\": 9999")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Consultar dados de produção retorna HTTP 200 e uma lista")
    void listarProducao() throws Exception {
        mockMvc.perform(get("/producao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("Consultar produção por máquina retorna apenas registros da máquina")
    void listarProducaoPorMaquina() throws Exception {
        mockMvc.perform(get("/producao/maquina/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].maquinaId").value(2));
    }

    @Test
    @DisplayName("Histórico de produção e consumo retorna totais por máquina")
    void historico() throws Exception {
        mockMvc.perform(get("/producao/historico"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].consumoTotalKw", notNullValue()))
                .andExpect(jsonPath("$[0].totalPecasProduzidas", notNullValue()));
    }

    @Test
    @DisplayName("Atualizar registro de produção (PUT) retorna HTTP 200")
    void atualizarProducao() throws Exception {
        mockMvc.perform(put("/producao/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"maquinaId": 2, "consumoKw": 9.0,
                                 "horarioAcionamento": "10:00", "pecasProduzidas": 95}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pecasProduzidas").value(95));
    }

    @Test
    @DisplayName("Excluir registro de produção (DELETE) retorna 204; inexistente retorna 404")
    void excluirProducao() throws Exception {
        String resposta = mockMvc.perform(post("/producao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PRODUCAO_JSON))
                .andReturn().getResponse().getContentAsString();
        String id = resposta.replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(delete("/producao/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/producao/" + id)).andExpect(status().isNotFound());
    }
}

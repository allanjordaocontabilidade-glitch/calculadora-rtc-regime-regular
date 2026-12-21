/*
 * Versão de Homologação/Testes
 */
package br.gov.serpro.rtc.testesintegracao.dadosabertos;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(locations = "classpath:application-testes.yml")
@ActiveProfiles("testes")
class Teste_dadosabertos_14_classificacoesIsPorNcm {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listaClassificacaoIsAplicavelAoNcmNaVigencia() throws Exception {
        mockMvc.perform(get("/calculadora/dados-abertos/classificacoes-tributarias/imposto-seletivo/ncm")
                .param("ncm", "24021000")
                .param("data", "2027-03-10")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasItem("000001")));
    }

    @Test
    void naoListaClassificacaoIsAntesDoInicioDaVigencia() throws Exception {
        mockMvc.perform(get("/calculadora/dados-abertos/classificacoes-tributarias/imposto-seletivo/ncm")
                .param("ncm", "24021000")
                .param("data", "2026-12-31")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void rejeitaNcmIncompleto() throws Exception {
        mockMvc.perform(get("/calculadora/dados-abertos/classificacoes-tributarias/imposto-seletivo/ncm")
                .param("ncm", "2402")
                .param("data", "2027-03-10")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest());
    }
}

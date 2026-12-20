package com.example.banque;

import com.example.banque.entities.*;
import com.example.banque.repositories.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BanqueGraphQLTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired CompteRepository comptes;
    @Autowired TransactionRepository transactions;

    private Long id;

    @BeforeEach
    void seed() {
        transactions.deleteAll();
        comptes.deleteAll();
        id = comptes.save(new Compte(null, new BigDecimal("1500.00"), LocalDate.of(2024,11,18), TypeCompte.COURANT)).getId();
        comptes.save(new Compte(null, new BigDecimal("3000.00"), LocalDate.of(2024,11,17), TypeCompte.EPARGNE));
    }

    private JsonNode call(String query) throws Exception {
        return call(query, Map.of());
    }

    private JsonNode call(String query, Map<String, Object> variables) throws Exception {
        var result = mvc.perform(post("/graphql").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("query", query, "variables", variables))))
                .andExpect(status().isOk()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode data(String query) throws Exception {
        return requireData(call(query));
    }

    private JsonNode requireData(JsonNode response) {
        assertFalse(response.has("errors"), response.toPrettyString());
        return response.get("data");
    }

    @Test
    void listeEtCompteParIdAvecVariable() throws Exception {
        JsonNode list = data("query { allComptes { id solde dateCreation type } }").get("allComptes");
        assertEquals(2, list.size());
        assertEquals(id.toString(), list.get(0).get("id").asText());
        assertEquals("2024-11-18", list.get(0).get("dateCreation").asText());
        assertEquals(1500.0, list.get(0).get("solde").asDouble());
        JsonNode one = requireData(call("query($id: ID) { compteById(id:$id) { id type solde } }",
                Map.of("id", id.toString()))).get("compteById");
        assertEquals("COURANT", one.get("type").asText());
        assertEquals(id.toString(), one.get("id").asText());
    }

    @Test
    void nouveauCompteEtStatistiques() throws Exception {
        JsonNode result = data("""
                mutation { saveCompte(compte:{solde:1500.0,dateCreation:"2024/11/18",type:COURANT}) {
                  id solde dateCreation type
                } }
                """).get("saveCompte");
        assertNotNull(result.get("id"));
        assertEquals("2024-11-18", result.get("dateCreation").asText());
        JsonNode stats = data("query { totalSolde { count sum average } }").get("totalSolde");
        assertEquals(3, stats.get("count").asInt());
        assertEquals(6000.0, stats.get("sum").asDouble());
        assertEquals(2000.0, stats.get("average").asDouble());
    }

    @Test
    void compteInexistant() throws Exception {
        JsonNode result = call("query { compteById(id:999999) { id } }");
        assertEquals("Compte 999999 not found", result.at("/errors/0/message").asText());
        assertEquals("NOT_FOUND", result.at("/errors/0/extensions/classification").asText());
    }

    @Test
    void depotRetraitEtSoldes() throws Exception {
        JsonNode deposit = data("mutation { addTransaction(transaction:{compteId:" + id +
                ",montant:500.0,date:\"2024/11/18\",type:DEPOT}) { id montant type compte { id solde } } }")
                .get("addTransaction");
        assertEquals(2000.0, deposit.at("/compte/solde").asDouble());

        JsonNode withdrawal = data("mutation { addTransaction(transaction:{compteId:" + id +
                ",montant:200.0,date:\"2024-11-19\",type:RETRAIT}) { id montant date type compte { solde } } }")
                .get("addTransaction");
        assertEquals(1800.0, withdrawal.at("/compte/solde").asDouble());
        assertEquals("2024-11-19", withdrawal.get("date").asText());

        var list = data("query { compteTransactions(id:" + id + ") { id montant date type compte { solde type } } }")
                .get("compteTransactions");
        assertEquals(2, list.size());
        assertEquals(1800.0, list.get(0).at("/compte/solde").asDouble());
        assertEquals(2, data("query { allTransactions { id compte { id solde } } }").get("allTransactions").size());

        var stats = data("query { transactionStats { count sumDepots sumRetraits } }").get("transactionStats");
        assertEquals(2, stats.get("count").asInt());
        assertEquals(500.0, stats.get("sumDepots").asDouble());
        assertEquals(200.0, stats.get("sumRetraits").asDouble());
        assertEquals(4800.0, data("query { totalSolde { sum } }").at("/totalSolde/sum").asDouble());
    }

    @Test
    void retraitRefuseNeChangePasSolde() throws Exception {
        var result = call("mutation { addTransaction(transaction:{compteId:" + id +
                ",montant:9999.0,date:\"2024-11-18\",type:RETRAIT}) { id } }");
        assertEquals("Solde insuffisant", result.at("/errors/0/message").asText());
        assertEquals(0, transactions.count());
        assertEquals(new BigDecimal("1500.00"), comptes.findById(id).orElseThrow().getSolde());
    }

    @Test
    void validationMontantEtDate() throws Exception {
        var result = call("mutation { addTransaction(transaction:{compteId:" + id +
                ",montant:-4,date:\"2024-11-18\",type:DEPOT}) { id } }");
        assertEquals("BAD_REQUEST", result.at("/errors/0/extensions/classification").asText());
        var date = call("mutation { saveCompte(compte:{solde:120,dateCreation:\"2024-02-30\",type:EPARGNE}) { id } }");
        assertTrue(date.at("/errors/0/message").asText().contains("Date invalide"));
        assertEquals(0, transactions.count());
    }

    @Test
    void modificationAvecIdentifiant() throws Exception {
        JsonNode update = data("mutation { saveCompte(compte:{id:" + id +
                ",solde:2200,dateCreation:\"2024-11-18\",type:EPARGNE}) { id solde type } }").get("saveCompte");
        assertEquals(id.toString(), update.get("id").asText());
        assertEquals(2200.0, update.get("solde").asDouble());
        assertEquals(2, comptes.count());
    }

    @Test
    void statistiquesVides() throws Exception {
        var tx = data("query { transactionStats { count sumDepots sumRetraits } }").get("transactionStats");
        assertEquals(0, tx.get("count").asInt());
        assertEquals(0.0, tx.get("sumDepots").asDouble());
        assertEquals(0.0, tx.get("sumRetraits").asDouble());
        comptes.deleteAll();
        var stats = data("query { totalSolde { count sum average } }").get("totalSolde");
        assertEquals(0, stats.get("count").asInt());
        assertEquals(0.0, stats.get("sum").asDouble());
        assertEquals(0.0, stats.get("average").asDouble());
    }
}

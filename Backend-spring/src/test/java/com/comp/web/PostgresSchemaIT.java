package com.comp.web;

import com.comp.web.model.entity.ERole;
import com.comp.web.model.entity.Role;
import com.comp.web.model.entity.User;
import com.comp.web.repository.RoleRepository;
import com.comp.web.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the Liquibase changelog on a real PostgreSQL (an embedded server, no Docker needed), lets Hibernate
 * validate the entities against it, and drives the queries whose behaviour differs between databases:
 * optional filters with null parameters, row locks, and the ranking aggregates.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PostgresSchemaIT {

    private static EmbeddedPostgres postgres;

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) throws IOException {
        if (postgres == null) {
            postgres = EmbeddedPostgres.builder().start();
        }
        registry.add("spring.datasource.url", () -> postgres.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @AfterAll
    static void stop() throws IOException {
        if (postgres != null) {
            postgres.close();
        }
    }

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private UserRepository users;
    @Autowired private RoleRepository roles;
    @Autowired private TransactionTemplate tx;

    @Test
    void theApiWorksOnPostgres() throws Exception {
        String mod = signup("pgmod");
        tx.executeWithoutResult(s -> {
            User user = users.findByUsername(mod).orElseThrow();
            Set<Role> set = new HashSet<>(user.getRoles());
            set.add(roles.findByName(ERole.ROLE_MODERATOR).orElseThrow());
            user.setRoles(set);
        });
        String modToken = signin(mod);

        Map<String, Object> problem = new LinkedHashMap<>();
        problem.put("title", "Sum");
        problem.put("description", "Add the numbers");
        problem.put("type", "MATH");
        problem.put("input_generator_code", "[2, 3]");
        problem.put("output_generator_code", "input[0] + input[1]");
        problem.put("difficulty_level", 2);
        problem.put("max_score", 25);
        long id = body(mvc.perform(post("/problems").header(HttpHeaders.AUTHORIZATION, "Bearer " + modToken)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(problem)))
                .andExpect(status().isCreated())).at("/data/id").asLong();

        String player = signin(signup("pgplayer"));
        mvc.perform(get("/problems/" + id + "/input").header(HttpHeaders.AUTHORIZATION, "Bearer " + player))
                .andExpect(status().isOk());
        JsonNode result = body(mvc.perform(post("/problems/submit")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + player)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("problem_id", id, "answer", "5"))))
                .andExpect(status().isOk()));
        assertThat(result.at("/data/score").asInt()).isEqualTo(25);

        // Null optional filters must bind on PostgreSQL.
        mvc.perform(get("/problems").header(HttpHeaders.AUTHORIZATION, "Bearer " + player)).andExpect(status().isOk());
        JsonNode board = body(mvc.perform(get("/rankings").header(HttpHeaders.AUTHORIZATION, "Bearer " + player))
                .andExpect(status().isOk()));
        assertThat(board.at("/data/0/total_score").asInt()).isEqualTo(25);
        assertThat(board.at("/data/0/rank").asInt()).isEqualTo(1);
        mvc.perform(get("/rankings").param("establishment", "Nowhere")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + player)).andExpect(status().isOk());
        mvc.perform(get("/problems").param("search", "su").param("type", "MATH")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + player)).andExpect(status().isOk());

        // Refresh takes a row lock.
        JsonNode session = signinBody(mod);
        mvc.perform(post("/auth/refreshtoken").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("refresh_token", session.get("refresh_token").asText()))))
                .andExpect(status().isOk());
    }

    private String signup(String name) throws Exception {
        mvc.perform(post("/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", name, "email", name + "@pg.io",
                                "password", "secret1"))))
                .andExpect(status().isCreated());
        return name;
    }

    private String signin(String name) throws Exception {
        return signinBody(name).get("access_token").asText();
    }

    private JsonNode signinBody(String name) throws Exception {
        return body(mvc.perform(post("/auth/signin").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", name, "password", "secret1"))))
                .andExpect(status().isOk()));
    }

    private JsonNode body(org.springframework.test.web.servlet.ResultActions actions) throws Exception {
        return json.readTree(actions.andReturn().getResponse().getContentAsString());
    }
}

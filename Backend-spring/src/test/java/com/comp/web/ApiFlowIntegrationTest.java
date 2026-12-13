package com.comp.web;

import com.comp.web.model.entity.ERole;
import com.comp.web.model.entity.Role;
import com.comp.web.model.entity.User;
import com.comp.web.repository.RoleRepository;
import com.comp.web.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Drives the API end to end over HTTP, against the schema Liquibase builds. Each test uses its own users,
 * so tests do not depend on each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiFlowIntegrationTest {

    private static final AtomicInteger SEQ = new AtomicInteger();
    private static final String DOUBLER_IN = "function generateInput() { return 1 + Math.floor(Math.random() * 1000); }";
    private static final String DOUBLER_OUT = "function generateOutput(n) { return n * 2; }";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private UserRepository users;
    @Autowired private RoleRepository roles;
    @Autowired private TransactionTemplate tx;

    // ---------------------------------------------------------------- auth

    @Test
    void signupIsAlwaysAPlainUserAndDuplicatesConflict() throws Exception {
        String name = unique("eve");
        Map<String, Object> body = Map.of("username", name, "email", name + "@x.io", "password", "secret1",
                "roles", Set.of("ROLE_ADMIN"));
        mvc.perform(post("/auth/signup").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated());

        Session s = signin(name, "secret1");
        assertThat(s.roles).containsExactly("ROLE_USER");

        mvc.perform(post("/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", name.toUpperCase(),
                                "email", "other-" + name + "@x.io", "password", "secret1"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Username is already taken"));
        mvc.perform(post("/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", unique("other"),
                                "email", name.toUpperCase() + "@X.io", "password", "secret1"))))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidSignupListsFieldErrors() throws Exception {
        mvc.perform(post("/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"a\",\"email\":\"nope\",\"password\":\"1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        String name = register("mallory");
        mvc.perform(post("/auth/signin").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", name, "password", "wrong-pass"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    void protectedEndpointsNeedAToken() throws Exception {
        mvc.perform(get("/problems")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(post("/auth/logout")).andExpect(status().isUnauthorized());
        mvc.perform(get("/problems").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshTokensRotateAndReuseRevokesTheSession() throws Exception {
        Session s = signin(register("rot"), "secret1");

        JsonNode first = refresh(s.refresh, 200);
        String newAccess = first.get("access_token").asText();
        String newRefresh = first.get("refresh_token").asText();
        assertThat(newRefresh).isNotEqualTo(s.refresh);

        // The old access token stops working once it has been refreshed.
        mvc.perform(auth(get("/users/me"), s.access)).andExpect(status().isUnauthorized());
        mvc.perform(auth(get("/users/me"), newAccess)).andExpect(status().isOk());

        // Replaying the used refresh token revokes everything, including the new pair.
        refresh(s.refresh, 401);
        mvc.perform(auth(get("/users/me"), newAccess)).andExpect(status().isUnauthorized());
        refresh(newRefresh, 401);
        refresh("unknown-token", 401);
    }

    @Test
    void logoutRevokesTheToken() throws Exception {
        Session s = signin(register("bye"), "secret1");
        mvc.perform(auth(post("/auth/logout"), s.access)).andExpect(status().isOk());
        mvc.perform(auth(get("/users/me"), s.access)).andExpect(status().isUnauthorized());
    }

    @Test
    void corsPreflightAllowsTheConfiguredOriginOnly() throws Exception {
        mvc.perform(options("/problems")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
        mvc.perform(options("/problems")
                        .header(HttpHeaders.ORIGIN, "https://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- problems and grading

    @Test
    void fullSolveFlowAwardsPointsOnce() throws Exception {
        Session mod = signin(registerWith("mod", ERole.ROLE_MODERATOR), "secret1");
        long problemId = createProblem(mod, "Double it", DOUBLER_IN, DOUBLER_OUT, 50);

        Session player = signin(register("player"), "secret1");

        // Submitting before fetching an input is refused.
        submit(player, problemId, "1").andExpect(status().isBadRequest());

        String input = getInput(player, problemId);
        assertThat(getInput(player, problemId)).as("the input is stable").isEqualTo(input);
        long expected = Long.parseLong(input) * 2;

        JsonNode wrong = body(submit(player, problemId, String.valueOf(expected + 1)).andExpect(status().isOk()));
        assertThat(wrong.at("/data/is_correct").asBoolean()).isFalse();
        assertThat(wrong.at("/data/score").asInt()).isZero();

        JsonNode right = body(submit(player, problemId, " " + expected + "\n").andExpect(status().isOk()));
        assertThat(right.at("/data/is_correct").asBoolean()).isTrue();
        assertThat(right.at("/data/score").asInt()).isEqualTo(50);
        assertThat(right.at("/data/total_score").asInt()).isEqualTo(50);

        JsonNode again = body(submit(player, problemId, String.valueOf(expected)).andExpect(status().isOk()));
        assertThat(again.at("/data/is_correct").asBoolean()).isTrue();
        assertThat(again.at("/data/score").asInt()).isZero();
        assertThat(again.at("/data/already_solved").asBoolean()).isTrue();

        JsonNode me = body(mvc.perform(auth(get("/users/me"), player.access)).andExpect(status().isOk()));
        assertThat(me.at("/data/total_score").asInt()).isEqualTo(50);
        assertThat(me.at("/data/solved_problems").asInt()).isEqualTo(1);
        assertThat(me.at("/data/total_submissions").asInt()).isEqualTo(3);

        JsonNode statusBody = body(mvc.perform(auth(get("/problems/" + problemId + "/status"), player.access)));
        assertThat(statusBody.at("/data/solved").asBoolean()).isTrue();
        assertThat(statusBody.at("/data/attempts").asInt()).isEqualTo(3);
        assertThat(statusBody.at("/data/best_score").asInt()).isEqualTo(50);

        JsonNode problem = body(mvc.perform(auth(get("/problems/" + problemId), player.access)));
        assertThat(problem.at("/data/solved").asBoolean()).isTrue();
        assertThat(problem.at("/data/solver_count").asInt()).isEqualTo(1);
        assertThat(problem.at("/data/output_generator_code").isMissingNode())
                .as("solvers never see the generator").isTrue();

        JsonNode ranking = body(mvc.perform(auth(get("/rankings/me"), player.access)));
        assertThat(ranking.at("/data/total_score").asInt()).isEqualTo(50);
        assertThat(ranking.at("/data/solved_problems").asInt()).isEqualTo(1);
        assertThat(ranking.at("/data/total_submissions").asInt()).isEqualTo(3);
    }

    @Test
    void generatorsAreCheckedBeforeSaving() throws Exception {
        Session mod = signin(registerWith("gen", ERole.ROLE_MODERATOR), "secret1");
        mvc.perform(auth(post("/problems"), mod.access).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(problemBody("Broken", null, "while(true){}", 10))))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(post("/problems"), mod.access).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(problemBody("Escape", null, "java.lang.System.exit(0)", 10))))
                .andExpect(status().isBadRequest());

        JsonNode preview = body(mvc.perform(auth(post("/problems/preview"), mod.access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("input_generator_code", "[1,2]",
                                "output_generator_code", "input[0] + input[1]"))))
                .andExpect(status().isOk()));
        assertThat(preview.at("/data/input").asText()).isEqualTo("[1,2]");
        assertThat(preview.at("/data/output").asText()).isEqualTo("3");
    }

    @Test
    void onlyAuthorsAndAdminsChangeProblems() throws Exception {
        Session author = signin(registerWith("auth", ERole.ROLE_MODERATOR), "secret1");
        Session otherMod = signin(registerWith("othr", ERole.ROLE_MODERATOR), "secret1");
        Session admin = signin(registerWith("admn", ERole.ROLE_ADMIN), "secret1");
        Session user = signin(register("usr"), "secret1");
        long id = createProblem(author, "Mine", DOUBLER_IN, DOUBLER_OUT, 10);

        String update = json.writeValueAsString(problemBody("Renamed", DOUBLER_IN, DOUBLER_OUT, 20));
        mvc.perform(auth(post("/problems"), user.access).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isForbidden());
        mvc.perform(auth(put("/problems/" + id), otherMod.access).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isForbidden());
        mvc.perform(auth(delete("/problems/" + id), otherMod.access)).andExpect(status().isForbidden());

        JsonNode own = body(mvc.perform(auth(get("/problems/" + id), author.access)));
        assertThat(own.at("/data/can_edit").asBoolean()).isTrue();
        assertThat(own.at("/data/output_generator_code").asText()).isEqualTo(DOUBLER_OUT);

        mvc.perform(auth(put("/problems/" + id), author.access).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Renamed"));
        mvc.perform(auth(put("/problems/" + id), admin.access).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk());
    }

    @Test
    void changingGeneratorsGivesNewInputsAndDeletingTakesPointsBack() throws Exception {
        Session mod = signin(registerWith("chg", ERole.ROLE_MODERATOR), "secret1");
        long id = createProblem(mod, "Constant", null, "'alpha'", 30);
        Session player = signin(register("chgp"), "secret1");

        getInput(player, id);
        submit(player, id, "alpha").andExpect(jsonPath("$.data.score").value(30));

        mvc.perform(auth(put("/problems/" + id), mod.access).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(problemBody("Constant", null, "'beta'", 30))))
                .andExpect(status().isOk());
        getInput(player, id);
        submit(player, id, "beta").andExpect(jsonPath("$.data.is_correct").value(true));

        mvc.perform(auth(delete("/problems/" + id), mod.access)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/problems/" + id), player.access)).andExpect(status().isNotFound());
        JsonNode me = body(mvc.perform(auth(get("/users/me"), player.access)));
        assertThat(me.at("/data/total_score").asInt()).isZero();
    }

    @Test
    void listingFiltersSortsAndPagesSafely() throws Exception {
        Session mod = signin(registerWith("lst", ERole.ROLE_MODERATOR), "secret1");
        String tag = unique("zq");
        createProblem(mod, tag + " easy", null, "1", 10, 1);
        createProblem(mod, tag + " hard", null, "1", 10, 9);

        JsonNode found = body(mvc.perform(auth(get("/problems").param("search", tag).param("difficulty", "9"),
                mod.access)).andExpect(status().isOk()));
        assertThat(found.at("/total_count").asInt()).isEqualTo(1);
        assertThat(found.at("/data/0/title").asText()).isEqualTo(tag + " hard");
        assertThat(found.at("/data/0/description").isMissingNode()).isTrue();

        JsonNode sorted = body(mvc.perform(auth(get("/problems").param("search", tag)
                .param("sortBy", "difficulty_level").param("sortDir", "desc"), mod.access)));
        assertThat(sorted.at("/data/0/difficulty_level").asInt()).isEqualTo(9);

        mvc.perform(auth(get("/problems").param("sortBy", "password"), mod.access)).andExpect(status().isBadRequest());
        mvc.perform(auth(get("/problems").param("size", "1000"), mod.access)).andExpect(status().isBadRequest());
        mvc.perform(auth(get("/problems").param("type", "NOPE"), mod.access)).andExpect(status().isBadRequest());

        JsonNode mine = body(mvc.perform(auth(get("/problems").param("mine", "true"), mod.access)));
        assertThat(mine.at("/total_count").asInt()).isEqualTo(2);
    }

    // ---------------------------------------------------------------- users, rankings, admin

    @Test
    void profileUpdatesAreValidated() throws Exception {
        Session s = signin(register("prof"), "secret1");
        mvc.perform(auth(put("/users/me"), s.access).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"display_name\":\"Ada\",\"country_code\":\"tn\",\"establishment\":\"INSAT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.display_name").value("Ada"))
                .andExpect(jsonPath("$.data.country_code").value("TN"));
        mvc.perform(auth(put("/users/me"), s.access).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"profile_image_url\":\"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(put("/users/me"), s.access).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"country_code\":\"TUN\"}"))
                .andExpect(status().isBadRequest());

        JsonNode pub = body(mvc.perform(auth(get("/users/" + s.username), s.access)).andExpect(status().isOk()));
        assertThat(pub.at("/data/email").isMissingNode()).as("public profiles hide email").isTrue();
    }

    @Test
    void passwordChangeNeedsTheCurrentPasswordAndSignsOut() throws Exception {
        Session s = signin(register("pwd"), "secret1");
        mvc.perform(auth(put("/users/me/password"), s.access).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"current_password\":\"nope\",\"new_password\":\"secret2\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(put("/users/me/password"), s.access).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"current_password\":\"secret1\",\"new_password\":\"secret2\"}"))
                .andExpect(status().isOk());
        mvc.perform(auth(get("/users/me"), s.access)).andExpect(status().isUnauthorized());
        signin(s.username, "secret2");
    }

    @Test
    void leaderboardRanksTiesTogetherAndFiltersByCountry() throws Exception {
        String country = "Z" + (char) ('A' + SEQ.incrementAndGet() % 26);
        Session mod = signin(registerWith("rk", ERole.ROLE_MODERATOR), "secret1");
        long p1 = createProblem(mod, unique("r1"), null, "'a'", 100);
        long p2 = createProblem(mod, unique("r2"), null, "'b'", 40);

        Session top = playerIn(country);
        Session tieA = playerIn(country);
        Session tieB = playerIn(country);
        solve(top, p1, "a");
        solve(top, p2, "b");
        solve(tieA, p2, "b");
        solve(tieB, p2, "b");

        JsonNode board = body(mvc.perform(auth(get("/rankings").param("country", country.toLowerCase()), top.access))
                .andExpect(status().isOk()));
        assertThat(board.at("/total_count").asInt()).isEqualTo(3);
        assertThat(board.at("/data/0/username").asText()).isEqualTo(top.username);
        assertThat(board.at("/data/0/rank").asInt()).isEqualTo(1);
        assertThat(board.at("/data/1/rank").asInt()).isEqualTo(2);
        assertThat(board.at("/data/2/rank").asInt()).isEqualTo(2);
        assertThat(board.at("/data/0/country_rank").asInt()).isEqualTo(1);

        // The tie spans a page boundary: the second page must keep rank 2.
        JsonNode page2 = body(mvc.perform(auth(get("/rankings").param("country", country)
                .param("size", "2").param("page", "1"), top.access)));
        assertThat(page2.at("/data/0/rank").asInt()).isEqualTo(2);
    }

    @Test
    void adminEndpointsAreForAdminsOnly() throws Exception {
        Session user = signin(register("nadm"), "secret1");
        Session admin = signin(registerWith("sadm", ERole.ROLE_ADMIN), "secret1");

        mvc.perform(auth(get("/admin/stats"), user.access)).andExpect(status().isForbidden());
        mvc.perform(auth(get("/admin/stats"), admin.access)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.users").isNumber());

        long userId = users.findByUsername(user.username).orElseThrow().getId();
        mvc.perform(auth(put("/admin/users/" + userId + "/roles"), admin.access)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"ROLE_MODERATOR\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles[0]").value("ROLE_MODERATOR"))
                .andExpect(jsonPath("$.data.roles[1]").value("ROLE_USER"));
        Session promoted = signin(user.username, "secret1");
        assertThat(promoted.roles).contains("ROLE_MODERATOR");

        long adminId = users.findByUsername(admin.username).orElseThrow().getId();
        mvc.perform(auth(put("/admin/users/" + adminId + "/roles"), admin.access)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"ROLE_USER\"]}"))
                .andExpect(status().isBadRequest());

        JsonNode list = body(mvc.perform(auth(get("/admin/users").param("q", user.username), admin.access)));
        assertThat(list.at("/total_count").asInt()).isEqualTo(1);
    }

    @Test
    void unknownResourcesAre404WithTheErrorShape() throws Exception {
        Session s = signin(register("nf"), "secret1");
        mvc.perform(auth(get("/problems/999999"), s.access))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/problems/999999"));
        mvc.perform(auth(post("/problems/submit"), s.access).contentType(MediaType.APPLICATION_JSON).content("{oops"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    // ---------------------------------------------------------------- helpers

    private record Session(String username, String access, String refresh, Set<String> roles) { }

    private static String unique(String prefix) {
        return prefix + SEQ.incrementAndGet();
    }

    private String register(String prefix) throws Exception {
        String name = unique(prefix);
        mvc.perform(post("/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", name, "email", name + "@test.io",
                                "password", "secret1"))))
                .andExpect(status().isCreated());
        return name;
    }

    private String registerWith(String prefix, ERole role) throws Exception {
        String name = register(prefix);
        tx.executeWithoutResult(status -> {
            User user = users.findByUsername(name).orElseThrow();
            Set<Role> set = new HashSet<>(user.getRoles());
            set.add(roles.findByName(role).orElseThrow());
            user.setRoles(set);
            users.save(user);
        });
        return name;
    }

    private Session playerIn(String country) throws Exception {
        Session s = signin(register("pl"), "secret1");
        mvc.perform(auth(put("/users/me"), s.access).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"country_code\":\"" + country + "\"}"))
                .andExpect(status().isOk());
        return s;
    }

    private Session signin(String username, String password) throws Exception {
        JsonNode body = body(mvc.perform(post("/auth/signin").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token_type").value("Bearer")));
        Set<String> roleNames = new HashSet<>();
        body.get("roles").forEach(r -> roleNames.add(r.asText()));
        return new Session(username, body.get("access_token").asText(), body.get("refresh_token").asText(), roleNames);
    }

    private JsonNode refresh(String refreshToken, int expectedStatus) throws Exception {
        MvcResult result = mvc.perform(post("/auth/refreshtoken").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("refresh_token", refreshToken))))
                .andExpect(status().is(expectedStatus))
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString());
    }

    private Map<String, Object> problemBody(String title, String in, String out, int maxScore) {
        return problemBody(title, in, out, maxScore, 3);
    }

    private Map<String, Object> problemBody(String title, String in, String out, int maxScore, int difficulty) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("title", title);
        body.put("description", "Solve: " + title);
        body.put("type", "NUMBER_GEN");
        body.put("input_generator_code", in);
        body.put("output_generator_code", out);
        body.put("difficulty_level", difficulty);
        body.put("max_score", maxScore);
        return body;
    }

    private long createProblem(Session author, String title, String in, String out, int maxScore) throws Exception {
        return createProblem(author, title, in, out, maxScore, 3);
    }

    private long createProblem(Session author, String title, String in, String out, int maxScore, int difficulty)
            throws Exception {
        JsonNode body = body(mvc.perform(auth(post("/problems"), author.access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(problemBody(title, in, out, maxScore, difficulty))))
                .andExpect(status().isCreated()));
        return body.at("/data/id").asLong();
    }

    private String getInput(Session s, long problemId) throws Exception {
        return body(mvc.perform(auth(get("/problems/" + problemId + "/input"), s.access))
                .andExpect(status().isOk())).at("/data/input").asText();
    }

    private org.springframework.test.web.servlet.ResultActions submit(Session s, long problemId, String answer)
            throws Exception {
        return mvc.perform(auth(post("/problems/submit"), s.access).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("problem_id", problemId, "answer", answer))));
    }

    private void solve(Session s, long problemId, String answer) throws Exception {
        getInput(s, problemId);
        submit(s, problemId, answer).andExpect(jsonPath("$.data.is_correct").value(true));
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private JsonNode body(org.springframework.test.web.servlet.ResultActions actions) throws Exception {
        return json.readTree(actions.andReturn().getResponse().getContentAsString());
    }
}

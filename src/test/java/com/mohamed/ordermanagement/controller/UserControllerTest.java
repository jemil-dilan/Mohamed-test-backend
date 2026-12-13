package com.mohamed.ordermanagement.controller;

import com.mohamed.ordermanagement.domain.user.Role;
import com.mohamed.ordermanagement.domain.user.User;
import com.mohamed.ordermanagement.repository.UserRepository;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

class UserControllerTest extends AbstractIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private static String signupBody(String email, String password, String confirmPassword) {
        return """
                {
                  "email": "%s",
                  "password": "%s",
                  "confirmPassword": "%s"
                }
                """.formatted(email, password, confirmPassword);
    }

    private static String loginBody(String email, String password) {
        return """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(email, password);
    }

    @Test
    void shouldReturnCreatedWithUserIdWhenSignupSucceeds() {
        String email = uniqueEmail();

        String response = given()
                .contentType(ContentType.JSON)
                .body(signupBody("  " + email.toUpperCase() + "  ", "Password123!", "Password123!"))
        .when()
                .post("/signup")
        .then()
                .statusCode(201)
                .body("id", notNullValue())
                .extract()
                .asString();

        UUID userId = UUID.fromString(JsonPath.from(response).getString("id"));

        User savedUser = userRepository.findById(userId).orElseThrow();
        assertThat(savedUser.getEmail()).isEqualTo(email);
        assertThat(savedUser.getRole()).isEqualTo(Role.USER);
        assertThat(savedUser.getCreatedAt()).isNotNull();
        assertThat(savedUser.getPasswordHash()).isNotEqualTo("Password123!");
        assertThat(passwordEncoder.matches("Password123!", savedUser.getPasswordHash())).isTrue();
    }

    @Test
    void shouldReturnConflictWhenEmailAlreadyExists() {
        String email = uniqueEmail();

        given()
                .contentType(ContentType.JSON)
                .body(signupBody(email, "Password123!", "Password123!"))
        .when()
                .post("/signup")
        .then()
                .statusCode(201);

        given()
                .contentType(ContentType.JSON)
                .body(signupBody("  " + email.toUpperCase() + "  ", "Password123!", "Password123!"))
        .when()
                .post("/signup")
        .then()
                .statusCode(409)
                .body("status", equalTo(409))
                .body("message", equalTo("Email is already registered"));

        assertThat(userRepository.existsByEmail(email)).isTrue();
    }

    @Test
    void shouldReturnBadRequestWhenPasswordsDoNotMatch() {
        String email = uniqueEmail();
        long usersBefore = userRepository.count();

        given()
                .contentType(ContentType.JSON)
                .body(signupBody(email, "Password123!", "Different123!"))
        .when()
                .post("/signup")
        .then()
                .statusCode(400)
                .body("status", equalTo(400))
                .body("message", equalTo("Password and confirmation do not match"));

        assertThat(userRepository.count()).isEqualTo(usersBefore);
        assertThat(userRepository.existsByEmail(email)).isFalse();
    }

    @Test
    void shouldReturnBadRequestWhenEmailIsInvalid() {
        long usersBefore = userRepository.count();

        given()
                .contentType(ContentType.JSON)
                .body(signupBody("not-an-email", "Password123!", "Password123!"))
        .when()
                .post("/signup")
        .then()
                .statusCode(400)
                .body("status", equalTo(400))
                .body("message", equalTo("Email must be valid"));

        assertThat(userRepository.count()).isEqualTo(usersBefore);
    }

    @Test
    void shouldReturnBadRequestWhenPasswordIsTooShort() {
        String email = uniqueEmail();
        long usersBefore = userRepository.count();

        given()
                .contentType(ContentType.JSON)
                .body(signupBody(email, "ab1", "ab1"))
        .when()
                .post("/signup")
        .then()
                .statusCode(400)
                .body("message", equalTo("Password must contain between 8 and 72 characters"));

        assertThat(userRepository.count()).isEqualTo(usersBefore);
        assertThat(userRepository.existsByEmail(email)).isFalse();
    }

    @Test
    void shouldReturnBadRequestWhenBodyIsMissing() {
        long usersBefore = userRepository.count();

        given()
                .contentType(ContentType.JSON)
        .when()
                .post("/signup")
        .then()
                .statusCode(400)
                .body("message", equalTo("Request body is missing or malformed"));

        assertThat(userRepository.count()).isEqualTo(usersBefore);
    }

    @Test
    void shouldReturnTokenWhenLoginSucceeds() {
        String email = uniqueEmail();

        given()
                .contentType(ContentType.JSON)
                .body(signupBody(email, "Password123!", "Password123!"))
        .when()
                .post("/signup")
        .then()
                .statusCode(201);

        given()
                .contentType(ContentType.JSON)
                .body(loginBody(email, "Password123!"))
        .when()
                .post("/login")
        .then()
                .statusCode(200)
                .body("accessToken", not(emptyOrNullString()))
                .body("tokenType", equalTo("Bearer"))
                .body("expiresIn", equalTo(3600));
    }

    @Test
    void shouldReturnUnauthorizedWhenLoginPasswordIsWrong() {
        String email = uniqueEmail();

        given()
                .contentType(ContentType.JSON)
                .body(signupBody(email, "Password123!", "Password123!"))
        .when()
                .post("/signup")
        .then()
                .statusCode(201);

        given()
                .contentType(ContentType.JSON)
                .body(loginBody(email, "WrongPassword123!"))
        .when()
                .post("/login")
        .then()
                .statusCode(401)
                .body("status", equalTo(401))
                .body("message", equalTo("Invalid email or password"));
    }

    @Test
    void shouldReturnUnauthorizedFromEntryPointWhenTokenIsMissing() {
        given()
        .when()
                .get("/order")
        .then()
                .statusCode(401)
                .body("status", equalTo(401))
                .body("message", equalTo("Authentication is required"))
                .body("path", equalTo("/order"));
    }

    @Test
    void shouldReturnForbiddenFromAccessDeniedHandlerWhenRoleIsInsufficient() {
        String email = uniqueEmail();

        given()
                .contentType(ContentType.JSON)
                .body(signupBody(email, "Password123!", "Password123!"))
        .when()
                .post("/signup")
        .then()
                .statusCode(201);

        String accessToken = given()
                .contentType(ContentType.JSON)
                .body(loginBody(email, "Password123!"))
        .when()
                .post("/login")
        .then()
                .statusCode(200)
                .extract()
                .path("accessToken");

        given()
                .header("Authorization", "Bearer " + accessToken)
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "name": "Admin only phone",
                          "description": "Created by an admin",
                          "price": 499.99,
                          "stock": 10
                        }
                        """)
        .when()
                .post("/product")
        .then()
                .statusCode(403)
                .body("status", equalTo(403))
                .body("message", equalTo("Access is denied"))
                .body("path", equalTo("/product"));
    }

    @Test
    void shouldReturnAuthenticatedUserProfile() {
        String email = uniqueEmail();

        given()
                .contentType(ContentType.JSON)
                .body(signupBody(email, "Password123!", "Password123!"))
        .when()
                .post("/signup")
        .then()
                .statusCode(201);

        String accessToken = given()
                .contentType(ContentType.JSON)
                .body(loginBody(email, "Password123!"))
        .when()
                .post("/login")
        .then()
                .statusCode(200)
                .extract()
                .path("accessToken");

        given()
                .header("Authorization", "Bearer " + accessToken)
        .when()
                .get("/me")
        .then()
                .statusCode(200)
                .body("id", notNullValue())
                .body("email", equalTo(email))
                .body("role", equalTo("USER"))
                .body("createdAt", notNullValue());
    }
}
